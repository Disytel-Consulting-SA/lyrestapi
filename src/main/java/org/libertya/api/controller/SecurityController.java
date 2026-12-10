package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.repository.LoginOptionsRepository;
import org.libertya.api.repository.UserRepository;
import org.libertya.api.security.JWTUtils;
import org.openXpertya.model.PO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.HashMap;
import java.util.Optional;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class SecurityController {

    private final JWTUtils jwtUtils;
    private final UserRepository userRepository;
    private final HttpServletRequest request;
    private final LoginOptionsRepository loginOptionsRepository;

    @PostMapping("/token/options")
    public ResponseEntity<List<Map<String, Object>>> loginOptions(
            @RequestHeader("username") String username,
            @RequestHeader("password") String password) {
        List<Map<String, Object>> options = loginOptionsRepository.retrieve(username, password);
        if (options.isEmpty())
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(options);
    }

    @PostMapping("/token")
    public ResponseEntity<String> keygen(Model model, @RequestHeader HashMap<String, String> credentials) {
        String username = credentials.get("username");
        String password = credentials.get("password");
        if (username == null || password == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            int clientId = Integer.parseInt(credentials.get("clientid"));
            int orgId = Integer.parseInt(credentials.get("orgid"));
            boolean contextual = "true".equalsIgnoreCase(credentials.remove("contextselectionrequired"));
            credentials.remove("multiclientauthorized");
            Optional<Integer> userId;
            if (contextual) {
                userId = loginOptionsRepository.authenticate(username, password, clientId, orgId);
                // El perfil se selecciona exclusivamente mediante /token/context.
                credentials.remove("roleid");
                credentials.put("contextselectionrequired", "true");
            } else {
                userId = userRepository.findUser(username, password,
                        String.valueOf(clientId), String.valueOf(orgId)).map(PO::getID);
                // La integración tradicional no requiere seleccionar un perfil.
                // Para contextos adicionales se exige una asignación activa autorizada.
                if (!userId.isPresent()) {
                    userId = loginOptionsRepository.authenticate(username, password, clientId, orgId);
                    if (userId.isPresent())
                        credentials.put("multiclientauthorized", "true");
                }
                String role = credentials.get("roleid");
                if (userId.isPresent() && role != null && !role.trim().isEmpty()
                        && !loginOptionsRepository.hasRole(userId.get(), clientId, orgId, Integer.parseInt(role)))
                    return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            if (!userId.isPresent())
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            credentials.put("userid", String.valueOf(userId.get()));
            return ResponseEntity.ok(jwtUtils.buildToken(credentials));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/token/context")
    public ResponseEntity<String> contextToken(@RequestHeader("roleid") Integer roleID) {
        try {
            UserInfo info = jwtUtils.infoOf(request);

            if (!loginOptionsRepository.hasRole(info.getUserID(), info.getClientID(), info.getOrgID(), roleID)) {
                return new ResponseEntity<>(null, HttpStatus.BAD_REQUEST);
            }

            String currentToken = request.getHeader("Authorization").replace("Bearer ", "");
            Date expiration = jwtUtils.validateToken(currentToken).getExpiration();

            HashMap<String, String> credentials = new HashMap<>();
            credentials.put("username", info.getUserName());
            credentials.put("userid", String.valueOf(info.getUserID()));
            credentials.put("clientid", String.valueOf(info.getClientID()));
            credentials.put("orgid", String.valueOf(info.getOrgID()));
            credentials.put("roleid", String.valueOf(roleID));

            return new ResponseEntity<>(jwtUtils.buildToken(credentials, expiration), HttpStatus.OK);

        } catch (AuthException e) {
            return new ResponseEntity<>(null, HttpStatus.FORBIDDEN);
        }
    }
}