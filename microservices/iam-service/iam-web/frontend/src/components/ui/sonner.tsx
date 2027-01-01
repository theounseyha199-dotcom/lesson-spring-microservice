import { Toaster as Sonner, type ToasterProps } from 'sonner';

const Toaster = ({ ...props }: ToasterProps) => (
  <Sonner
    theme="light"
    richColors
    position="top-right"
    toastOptions={{
      classNames: {
        toast: 'rounded-xl border border-border shadow-lg font-sans',
      },
    }}
    {...props}
  />
);

export { Toaster };
