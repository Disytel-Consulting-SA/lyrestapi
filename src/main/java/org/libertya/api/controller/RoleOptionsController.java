package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.exception.AuthException;
import org.libertya.api.repository.LoginOptionsRepository;
import org.libertya.api.common.UserInfo;
import org.libertya.api.security.JWTUtils;
import org.libertya.api.stub.iface.RoleoptionsApi;
import org.libertya.api.stub.model.RoleOption;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class RoleOptionsController implements RoleoptionsApi {

    private final LoginOptionsRepository repository;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    @Override
    public ResponseEntity<List<RoleOption>> retrieveRoleOptions() {
        try {
            UserInfo info = jwt.infoOf(request);
            return ResponseEntity.ok(repository.roles(info.getUserID(), info.getClientID(), info.getOrgID()));
        } catch (AuthException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }
}