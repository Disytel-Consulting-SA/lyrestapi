package org.libertya.api.security;

import io.jsonwebtoken.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component @RequiredArgsConstructor
public class JWTAuthorizationFilter extends OncePerRequestFilter {

    private final String HEADER = "Authorization";
    private final String PREFIX = "Bearer ";

    @Autowired
    private final JWTUtils jwtUtils;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        try {
            // Valid token?
            if (tokenExists(request, response) && validateToken(request).get("authorities") != null)   {
                Claims claims = validateToken(request);
                if (Boolean.TRUE.equals(claims.get("contextSelectionRequired"))) {
                    String path = request.getServletPath();
                    boolean allowed = ("GET".equals(request.getMethod()) && "/v1.0/roles/options".equals(path))
                            || ("POST".equals(request.getMethod()) && "/token/context".equals(path));
                    if (!allowed) {
                        SecurityContextHolder.clearContext();
                        response.sendError(HttpStatus.FORBIDDEN.value(), "Se requiere seleccionar un perfil");
                        return;
                    }
                }
                setUpSpringAuthentication(claims);
            } else {
                SecurityContextHolder.clearContext();
            }
            filterChain.doFilter(request, response);
        } catch (ExpiredJwtException | UnsupportedJwtException | MalformedJwtException e) {
            SecurityContextHolder.clearContext();
            response.setHeader("X-Libertya-Session-Invalid", "true");
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.sendError(HttpStatus.FORBIDDEN.value(), e.getMessage());
        } catch (JwtException e2) {
            SecurityContextHolder.clearContext();
            response.setHeader("X-Libertya-Session-Invalid", "true");
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.sendError(HttpStatus.FORBIDDEN.value(), e2.getMessage());
        }
    }

    private Claims validateToken(HttpServletRequest request) {
        String jwtToken = request.getHeader(HEADER).trim().replace(PREFIX, "");
        return jwtUtils.validateToken(jwtToken);
    }

    private void setUpSpringAuthentication(Claims claims) {
        @SuppressWarnings("unchecked")
        List<String> authorities = (List) claims.get("authorities");
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(claims.getSubject(), null,
                authorities.stream().map(SimpleGrantedAuthority::new).collect(Collectors.toList()));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private boolean tokenExists(HttpServletRequest req, HttpServletResponse res) {
        String authenticationHeader = req.getHeader(HEADER);
        return (authenticationHeader != null && authenticationHeader.startsWith(PREFIX));
    }
}
