package istad.ha.iamservice.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards React SPA routes to the built index.html bundle served from classpath:/static/.
 */
@Controller
public class SpaController {
    @GetMapping({
            "/",
            "/login",
            "/register",
            "/forgot-password",
            "/auth/callback",
            "/oauth2/consent",
            "/federation/complete",
            "/dashboard",
            "/account",
            "/account/{*path}",
            "/admin",
            "/admin/{*path}",
            "/profile/accounts"
    })
    public String spa() {
        return "forward:/index.html";
    }
}
