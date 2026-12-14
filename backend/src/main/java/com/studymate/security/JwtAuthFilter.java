package com.studymate.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.studymate.repository.UserRepository;
import java.io.IOException;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UserDetailsService users;
    private final UserRepository userRepository;

    public JwtAuthFilter(JwtService jwt, UserDetailsService users, UserRepository userRepository) {
        this.jwt = jwt; this.users = users; this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(7);
            try {
                String email = jwt.extractEmail(token);
                UserDetails details = users.loadUserByUsername(email);
                var user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
                if (jwt.isValid(token, details.getUsername(), user.getTokenVersion())) {
                    var auth = new UsernamePasswordAuthenticationToken(
                        details, null, details.getAuthorities());
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (RuntimeException ignored) {
                // Invalid/expired tokens remain unauthenticated; authorization handles the response.
            }
        }
        chain.doFilter(request, response);
    }
}
