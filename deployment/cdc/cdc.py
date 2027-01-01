#!/usr/bin/env python3
"""Local PostgreSQL -> Kafka -> MongoDB CDC setup, inspection and smoke test.

No application dependencies. Run from any directory with Python 3 and Docker.
Secrets stay in the ignored .local/cdc directory and travel to SQL over stdin.
"""
import argparse
import json
import os
from pathlib import Path
import secrets
import subprocess
import time
import urllib.error
import urllib.request
import uuid

ROOT = Path(__file__).resolve().parents[2]
LOCAL = ROOT / '.local/cdc'
API = 'http://127.0.0.1:18083'
TABLES = ('orders', 'order_items', 'order_addresses', 'cdc_probe')
SOURCE = 'order-postgres-source'
NAMES = (SOURCE,) + tuple('order-mongodb-' + t.replace('_', '-') for t in TABLES)


def run(args, stdin=None):
    result = subprocess.run(args, input=stdin, text=True, capture_output=True)
    if result.returncode:
        # Do not echo stdin, command arguments, or potentially secret-bearing logs.
        raise RuntimeError('Command failed: ' + ' '.join(args[:3]) + '\n' + result.stderr[-2000:])
    return result.stdout.strip()


def sql(statement):
    return run(['docker', 'exec', '-i', 'ite-postgres', 'psql', '-X', '-U',
                'iteuser', '-d', 'db_order', '-v', 'ON_ERROR_STOP=1', '-At'], statement)


def mongo(script, database='admin'):
    # Existing root credentials are read inside the container, never printed.
    prefix = '''const admin = db.getSiblingDB('admin');
if (!admin.auth(process.env.MONGO_INITDB_ROOT_USERNAME,
                process.env.MONGO_INITDB_ROOT_PASSWORD)) throw Error('Mongo authentication failed');
'''
    return run(['docker', 'exec', '-i', 'mongodb', 'mongosh', '--quiet',
                '--norc', database, '--eval', prefix + script])


def request(path, payload=None):
    data = None if payload is None else json.dumps(payload).encode()
    req = urllib.request.Request(API + path, data=data,
                                 headers={'Content-Type': 'application/json'},
                                 method='GET' if payload is None else 'PUT')
    try:
        with urllib.request.urlopen(req, timeout=15) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        # Connector configs can contain resolved secrets; never print HTTP bodies.
        raise RuntimeError(f'Connect request {path} failed: HTTP {error.code}') from None


def wait_for(check, description, timeout=180):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            if check():
                print('PASS: ' + description, flush=True)
                return
        except (RuntimeError, OSError, ValueError):
            pass
        time.sleep(2)
    raise RuntimeError('Timed out: ' + description)


def prepare():
    wait_for(lambda: sql('SELECT 1;') == '1', 'PostgreSQL ready', 90)
    LOCAL.mkdir(parents=True, exist_ok=True, mode=0o700)
    state = LOCAL / 'credentials.json'
    if state.exists():
        credentials = json.loads(state.read_text())
    else:
        credentials = {'pg_password': secrets.token_hex(24),
                       'mongo_password': secrets.token_hex(24)}
        fd = os.open(state, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
        with os.fdopen(fd, 'w') as stream:
            json.dump(credentials, stream)
    pg_password = credentials['pg_password']
    mongo_password = credentials['mongo_password']
    # Generated hex credentials are safe to embed in SQL literals and URI values.
    if not all(len(value) == 48 and all(c in '0123456789abcdef' for c in value)
               for value in (pg_password, mongo_password)):
        raise RuntimeError('Unexpected local credential format')
    props = LOCAL / 'connector.properties'
    fd = os.open(props, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    with os.fdopen(fd, 'w') as stream:
        stream.write(f'pg.password={pg_password}\n')
        stream.write('mongo.uri=mongodb://order_cdc:' + mongo_password +
                     '@mongodb:27017/istad_order_cdc?authSource=istad_order_cdc\n')
    # The host directory is private (0700). Only this file is bind-mounted into
    # the worker, whose non-root UID must be able to read it.
    os.chmod(LOCAL, 0o700)
    os.chmod(props, 0o644)
    wal = sql('SHOW wal_level;')
    if wal != 'logical':
        sql("ALTER SYSTEM SET wal_level = 'logical';")
        print('Restarting PostgreSQL to activate logical WAL.', flush=True)
        run(['docker', 'restart', 'ite-postgres'])
        wait_for(lambda: sql('SELECT 1;') == '1', 'PostgreSQL ready after restart', 90)
    sql(f"""
DO $$ BEGIN
  IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname='order_cdc') THEN
    CREATE ROLE order_cdc LOGIN REPLICATION;
  END IF;
END $$;
ALTER ROLE order_cdc WITH LOGIN REPLICATION PASSWORD '{pg_password}';
GRANT CONNECT ON DATABASE db_order TO order_cdc;
GRANT USAGE ON SCHEMA public TO order_cdc;
CREATE TABLE IF NOT EXISTS public.cdc_probe (
  id integer PRIMARY KEY,
  message text NOT NULL
);
GRANT SELECT ON public.orders, public.order_items, public.order_addresses,
                public.cdc_probe TO order_cdc;
DO $$ BEGIN
  IF NOT EXISTS (SELECT FROM pg_publication WHERE pubname='order_cdc_publication') THEN
    CREATE PUBLICATION order_cdc_publication
      FOR TABLE public.orders, public.order_items, public.order_addresses, public.cdc_probe;
  END IF;
END $$;
ALTER PUBLICATION order_cdc_publication SET TABLE
  public.orders, public.order_items, public.order_addresses, public.cdc_probe;
INSERT INTO public.cdc_probe(id,message) VALUES (1,'initial snapshot')
ON CONFLICT (id) DO NOTHING;
""")
    user = json.dumps({'user': 'order_cdc', 'pwd': mongo_password,
                       'roles': [{'role': 'readWrite', 'db': 'istad_order_cdc'}]})
    mongo("const target=db.getSiblingDB('istad_order_cdc'); const spec=" + user +
          "; if(target.getUser(spec.user)) target.updateUser(spec.user,{pwd:spec.pwd,roles:spec.roles});"
          " else target.createUser(spec);")
    print('Prepared logical WAL, dedicated accounts, publication and snapshot probe.', flush=True)


def register():
    wait_for(lambda: len(request('/connector-plugins')) > 0, 'Kafka Connect REST API ready')
    plugins = {item['class'] for item in request('/connector-plugins')}
    for plugin in ('io.debezium.connector.postgresql.PostgresConnector',
                   'com.mongodb.kafka.connect.MongoSinkConnector'):
        if plugin not in plugins:
            raise RuntimeError('Missing connector plugin: ' + plugin)
    common = {'tasks.max': '1',
              'key.converter': 'org.apache.kafka.connect.json.JsonConverter',
              'key.converter.schemas.enable': 'true',
              'value.converter': 'org.apache.kafka.connect.json.JsonConverter',
              'value.converter.schemas.enable': 'true'}
    source = dict(common, **{
        'connector.class': 'io.debezium.connector.postgresql.PostgresConnector',
        'database.hostname': 'ite-postgres', 'database.port': '5432',
        'database.user': 'order_cdc',
        'database.password': '${file:/run/cdc/connector.properties:pg.password}',
        'database.dbname': 'db_order', 'plugin.name': 'pgoutput',
        'topic.prefix': 'cdc_order', 'slot.name': 'order_cdc_slot',
        'publication.name': 'order_cdc_publication',
        'publication.autocreate.mode': 'disabled',
        'table.include.list': ','.join('public.' + t for t in TABLES),
        'snapshot.mode': 'initial', 'decimal.handling.mode': 'string',
        'heartbeat.interval.ms': '10000',
        'heartbeat.action.query': 'SELECT 1',
        'include.schema.changes': 'false'})
    configs = {SOURCE: source}
    for table in TABLES:
        name = 'order-mongodb-' + table.replace('_', '-')
        configs[name] = dict(common, **{
            'connector.class': 'com.mongodb.kafka.connect.MongoSinkConnector',
            'topics': 'cdc_order.public.' + table,
            'connection.uri': '${file:/run/cdc/connector.properties:mongo.uri}',
            'database': 'istad_order_cdc', 'collection': table,
            'change.data.capture.handler':
                'com.mongodb.kafka.connect.sink.cdc.debezium.rdbms.postgres.PostgresHandler'})
    directory = Path(__file__).parent / 'connectors'
    directory.mkdir(exist_ok=True)
    for name, config in configs.items():
        (directory / (name + '.json')).write_text(json.dumps(config, indent=2) + '\n')
        request('/connectors/' + name + '/config', config)
        print('Registered ' + name, flush=True)
    wait_for(healthy, 'all connectors and tasks RUNNING')


def healthy():
    for name in NAMES:
        status = request('/connectors/' + name + '/status')
        if status['connector']['state'] != 'RUNNING' or not status['tasks']:
            return False
        if any(t['state'] != 'RUNNING' for t in status['tasks']):
            return False
    return True


def status():
    for name in NAMES:
        data = request('/connectors/' + name + '/status')
        print(name + ': ' + data['connector']['state'] + ' tasks=' +
              ','.join(t['state'] for t in data['tasks']))
    print(sql("SELECT slot_name,active,pg_size_pretty(pg_wal_lsn_diff(pg_current_wal_lsn(),"
              "restart_lsn)) AS retained_wal FROM pg_replication_slots WHERE slot_name='order_cdc_slot';"))


def probe_matches(message):
    expression = "{'_id.id':1,message:" + json.dumps(message) + "}"
    return 'CDC_MATCH=1' in mongo("print('CDC_MATCH='+db.getSiblingDB('istad_order_cdc')"
                                 '.cdc_probe.countDocuments(' + expression + '));')


def verify():
    wait_for(healthy, 'all connectors healthy')
    # First run proves that the pre-existing row was captured; later runs verify
    # the persistent row remains available without forcing another snapshot.
    wait_for(lambda: probe_matches('initial snapshot'), 'initial snapshot row present in MongoDB')
    marker = 'cdc-' + secrets.token_hex(6)
    sql("UPDATE public.cdc_probe SET message='" + marker + "' WHERE id=1;")
    wait_for(lambda: probe_matches(marker), 'UPDATE replicated to MongoDB')
    sql('DELETE FROM public.cdc_probe WHERE id=1;')
    wait_for(lambda: 'CDC_MATCH=0' in mongo("print('CDC_MATCH='+db.getSiblingDB('istad_order_cdc')"
             ".cdc_probe.countDocuments({'_id.id':1}));"), 'DELETE replicated to MongoDB')
    sql("INSERT INTO public.cdc_probe VALUES (1,'initial snapshot');")
    wait_for(lambda: probe_matches('initial snapshot'), 'INSERT replicated to MongoDB')
    verify_order_tables()
    print('Verified snapshot, update, delete, insert, UUIDs, composite keys and decimals.', flush=True)


def verify_order_tables():
    order_id, address_id = str(uuid.uuid4()), str(uuid.uuid4())
    def matches(table, query):
        return 'CDC_MATCH=1' in mongo("print('CDC_MATCH='+db.getSiblingDB('istad_order_cdc')."
                                     + table + '.countDocuments(' + json.dumps(query) + '));')
    try:
        sql(f"""BEGIN;
INSERT INTO public.order_addresses(id,city,postal_code,street)
VALUES ('{address_id}','CDC smoke test','00000','Temporary CDC test');
INSERT INTO public.orders(id,price,order_status,order_address_id)
VALUES ('{order_id}',12.34,'PENDING','{address_id}');
INSERT INTO public.order_items(id,order_id,price,quantity,sub_total)
VALUES (1,'{order_id}',12.34,1,12.34);
COMMIT;""")
        wait_for(lambda: matches('orders', {'_id.id': order_id, 'price': '12.34'}),
                 'order UUID and precise decimal replicated')
        wait_for(lambda: matches('order_addresses', {'_id.id': address_id}),
                 'order address replicated')
        wait_for(lambda: matches('order_items', {'_id.id': 1, '_id.order_id': order_id}),
                 'order item with composite key replicated')
    finally:
        sql(f"""BEGIN;
DELETE FROM public.order_items WHERE order_id='{order_id}';
DELETE FROM public.orders WHERE id='{order_id}';
DELETE FROM public.order_addresses WHERE id='{address_id}';
COMMIT;""")
    for table, query in [('orders', {'_id.id': order_id}),
                         ('order_addresses', {'_id.id': address_id}),
                         ('order_items', {'_id.id': 1, '_id.order_id': order_id})]:
        wait_for(lambda t=table, q=query: 'CDC_MATCH=0' in mongo(
            "print('CDC_MATCH='+db.getSiblingDB('istad_order_cdc')." + t +
            '.countDocuments(' + json.dumps(q) + '));'), 'temporary ' + table + ' row removed')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command', choices=('prepare', 'register', 'status', 'verify'))
    args = parser.parse_args()
    try:
        globals()[args.command]()
    except Exception as error:
        raise SystemExit(str(error)) from None
