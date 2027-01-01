package istad.ha.iamservice.infrastructure.config;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.usecase.LoadUserForAuthenticationUseCase;
import istad.ha.iamservice.infrastructure.security.IamUserPrincipal;

@Service
@RequiredArgsConstructor
public class UserDetailServiceImpl implements UserDetailsService {
    private final LoadUserForAuthenticationUseCase load;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        try {
            return IamUserPrincipal.from(load.execute(username));
        } catch (ApplicationException ex) {
            if ("not_found".equals(ex.code())) throw new UsernameNotFoundException("User not found");
            throw ex;
        }
    }
}
