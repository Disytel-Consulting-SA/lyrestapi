package org.libertya.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.repository.UserRepository;
import org.libertya.api.repository.LoginOptionsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

@Component @RequiredArgsConstructor
public class JWTUtils {

    @Value("${security.token.secret}")
    private String secretKey;

    @Value("${security.token.exp.days}")
    private Long expDays;

    @Value("${security.access.validate.user}")
    private String validateUser;

    @Autowired
    UserRepository repository;

    @Autowired
    LoginOptionsRepository loginOptionsRepository;

    /** Generacion de un nuevo token para el username indicado */
    public String buildToken(HashMap<String, String> credentials) {
        return buildToken(credentials, null);
    }

    /** Generacion de un nuevo token para el username indicado, forzando expiration */
    public String buildToken(HashMap<String, String> credentials, Date expiration) {

        String userName = credentials.get("username");
        Integer userID = Integer.parseInt(credentials.get("userid"));
        Integer clientID = Integer.parseInt(credentials.get("clientid"));
        Integer orgID = Integer.parseInt(credentials.get("orgid"));
        String roleID = credentials.get("roleid");

        List<GrantedAuthority> grantedAuthorities =
                AuthorityUtils.commaSeparatedStringToAuthorityList("ROLE_USER");

        JwtBuilder builder = Jwts
                .builder()
                .setId("JWTBuilder")
                .setSubject(userName)
                .claim("authorities",
                        grantedAuthorities.stream()
                                .map(GrantedAuthority::getAuthority)
                                .collect(Collectors.toList()))
                .claim("userName", userName)
                .claim("userID", userID)
                .claim("clientID", clientID)
                .claim("orgID", orgID);

        if (roleID != null && !roleID.trim().isEmpty()) {
            builder.claim("roleID", Integer.parseInt(roleID));
        }

        if ("true".equals(credentials.get("contextselectionrequired")))
            builder.claim("contextSelectionRequired", true);

        if ("true".equals(credentials.get("multiclientauthorized")))
            builder.claim("multiClientAuthorized", true);

        Date effectiveExpiration = expiration != null
                ? expiration
                : new Date(System.currentTimeMillis() + getExpirationMillis(credentials));

        String token = builder
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(effectiveExpiration)
                .signWith(SignatureAlgorithm.HS512, secretKey.getBytes())
                .compact();

        return "Bearer " + token;
    }

    /** Validacion de token */
    public Claims validateToken(String jwtToken) {
        return Jwts.parser().setSigningKey(secretKey.getBytes()).parseClaimsJws(jwtToken).getBody();
    }

    /** Vuelca en una instancia de UserInfo la informacion asociada al request */
    public UserInfo infoOf(HttpServletRequest request) throws AuthException  {
        try {
            String token = request.getHeader("Authorization").replace("Bearer ", "");
            Claims claims = Jwts.parser().setSigningKey(secretKey.getBytes()).parseClaimsJws(token).getBody();
            String userName = requiredClaim(claims, "userName");
            String userID = requiredClaim(claims, "userID");
            String clientID = requiredClaim(claims, "clientID");
            String orgID = requiredClaim(claims, "orgID");
            Object roleClaim = claims.get("roleID");
            Integer roleID = roleClaim != null ? Integer.parseInt(roleClaim.toString()) : null;
            int uid = Integer.parseInt(userID);
            int cid = Integer.parseInt(clientID);
            int oid = Integer.parseInt(orgID);
            boolean restricted = Boolean.TRUE.equals(claims.get("contextSelectionRequired"));
            if (roleID != null || restricted) {
                if (!repository.isActiveIdentity(userName, uid)
                        || (roleID != null
                            ? !loginOptionsRepository.hasRole(uid, cid, oid, roleID)
                            : loginOptionsRepository.roles(uid, cid, oid).isEmpty()))
                    throw new AuthException("Contexto no autorizado");
            } else if (Boolean.TRUE.equals(claims.get("multiClientAuthorized"))) {
                // Un contexto adicional no debe sobrevivir a la revocación de su acceso.
                if (!repository.isActiveIdentity(userName, uid)
                        || loginOptionsRepository.roles(uid, cid, oid).isEmpty())
                    throw new AuthException("Contexto no autorizado");
            } else if ("Y".equalsIgnoreCase(validateUser)
                    && !repository.findActiveUser(userName, clientID, orgID).isPresent()) {
                throw new AuthException("Usuario inexistente o inactivo");
            }
            return UserInfo.of(userName, Integer.parseInt(userID), Integer.parseInt(clientID), Integer.parseInt(orgID), roleID);
        } catch (AuthException e) {
            throw e;
        } catch (Exception e) {
            throw new AuthException("Error Autenticacion JWT.: " + e.getMessage());
        }
    }

    private String requiredClaim(Claims claims, String name) throws AuthException {
        Object value = claims.get(name);
        if (value == null) {
            throw new AuthException("Falta claim JWT: " + name);
        }
        return value.toString();
    }


    private long getExpirationMillis(HashMap<String, String> credentials) {

        // Duración máxima/default configurada actualmente en application.properties.
        long defaultMillis = expDays * 24L * 60L * 60L * 1000L;
        String expirationMinutes = credentials.get("expirationminutes");
        //  Si el request no pide una duración específica, conservar comportamiento histórico.
        if (expirationMinutes == null || expirationMinutes.trim().isEmpty()) {
            return defaultMillis;
        }
        try {
            long minutes = Long.parseLong(expirationMinutes);
            if (minutes <= 0) {
                return defaultMillis;
            }
            long requestedMillis = minutes * 60L * 1000L;
            // Nunca permitir que el request extienda la duración máxima definida por servidor.
            return Math.min(requestedMillis, defaultMillis);
        } catch (NumberFormatException e) {
            // Valor inválido: comportamiento histórico.
            return defaultMillis;
        }
    }
}
