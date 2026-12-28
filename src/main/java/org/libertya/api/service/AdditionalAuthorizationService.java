package org.libertya.api.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.ModelException;
import org.libertya.api.repository.LoginOptionsRepository;
import org.libertya.api.stub.model.RoleOption;
import org.openXpertya.model.MClientInfo;
import org.openXpertya.model.MProcess;
import org.openXpertya.reflection.CallResult;
import org.openXpertya.util.AUserAuthModel;
import org.openXpertya.util.DB;
import org.openXpertya.util.Env;
import org.openXpertya.util.UserAuthData;
import org.openXpertya.util.UserAuthorizationOperation;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

/**
 * Adaptador de autorizaciones de usuario para REST. La operación es seleccionada
 * por el servidor y la identidad del autorizante nunca proviene del cliente.
 */
@Service
@RequiredArgsConstructor
public class AdditionalAuthorizationService {
    private final LoginOptionsRepository loginOptions;
    private final Map<String, Attempts> failures = new HashMap<>();
    private static final long WINDOW_MS = 60_000;
    private static final int MAX_FAILURES = 5;
    private static final int MAX_TRACKED_USERS = 10000;
    private static final String DENIED = "No se pudo autorizar la operación. Verifique las credenciales y permisos del autorizante";

    public static class Credentials {
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        public String username;
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        public String password;

        @Override
        public String toString() { return "Credentials[REDACTED]"; }
    }

    private static class Attempts {
        final long expires;
        int count;
        Attempts(long now) { expires = now + WINDOW_MS; }
    }

    public String mode(Properties ctx, int clientId) {
        return MClientInfo.get(ctx, clientId).isUniqueKeyActive() ? "unique_key" : "user_password";
    }

    /**
     * Se llama bajo el contexto y lock de la emisión. En el primer control
     * sólo se valida; en el segundo se registra la concesión antes de emitir.
     */
    public void authorize(UserInfo operator, Properties ctx, int orgId, String operation,
                          Credentials credentials, String expectedMode, String auditDescription,
                          BigDecimal amount, boolean record) throws ModelException {
        String key = operator.getClientID() + ":" + operator.getUserID();
        if (!record) checkAttempts(key);
        try {
            boolean unique = "unique_key".equals(expectedMode);
            if (!expectedMode.equals(mode(ctx, operator.getClientID()))
                    || credentials == null || credentials.password == null
                    || credentials.password.trim().isEmpty() || credentials.password.length() > 512
                    || (unique && credentials.username != null && !credentials.username.trim().isEmpty())
                    || (!unique && (credentials.username == null || credentials.username.trim().isEmpty()
                            || credentials.username.length() > 255)))
                throw new ModelException(DENIED);

            int userId = findUser(operator.getClientID(), unique, credentials);
            // CORE resuelve el proceso por UID/Value, tal como Swing.
            UserAuthorizationOperation auth = new UserAuthorizationOperation(operation, auditDescription,
                    record, Env.getTimestamp(), amount, null);
            Integer processId = auth.getAuthProcessID();
            if (processId == null || processId <= 0) throw new ModelException(DENIED);
            MProcess process = MProcess.get(ctx, processId);
            if (process == null || process.getID() != processId || !process.isActive()
                    || (process.getAD_Client_ID() != 0 && process.getAD_Client_ID() != operator.getClientID())
                    || (process.getAD_Org_ID() != 0 && process.getAD_Org_ID() != orgId)
                    || !hasAuthorizedRole(operator.getClientID(), orgId, userId, processId))
                throw new ModelException(DENIED);

            // MUser.get(nombre, clave) en CORE concatena SQL. El ID se obtiene
            // únicamente mediante la consulta parametrizada anterior. A partir
            // de allí CORE valida vencimiento, permisos y genera la auditoría.
            UserAuthData data = new UserAuthData(userId);
            data.setForPOS(false);
            data.setPosSupervisor(false);
            data.setAuthOperations(Collections.singletonList(auth));
            CallResult result = AUserAuthModel.get().validateAuthorization(data);
            if (result == null || result.isError()) throw new ModelException(DENIED);
        } catch (ModelException e) {
            if (!record) recordFailure(key);
            throw e;
        } catch (SQLException | RuntimeException e) {
            // Los errores JDBC pueden contener parámetros sensibles. Nunca
            // propagar causas, mensajes ni valores de credenciales al log REST.
            if (!record) recordFailure(key);
            throw new ModelException(DENIED);
        }
    }

    private int findUser(int clientId, boolean unique, Credentials credentials)
            throws SQLException, ModelException {
        String sql = "SELECT AD_User_ID FROM AD_User WHERE AD_Client_ID=? AND IsActive='Y' AND Password=?"
                + (unique ? "" : " AND Name=?");
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, clientId);
            ps.setString(2, credentials.password);
            if (!unique) ps.setString(3, credentials.username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ModelException(DENIED);
                int id = rs.getInt(1);
                // No elegir arbitrariamente entre credenciales duplicadas.
                if (id <= 0 || rs.next()) throw new ModelException(DENIED);
                return id;
            }
        }
    }

    /**
     * Verificación fail-closed adicional a CORE: PO.hasAccessToComponent
     * conserva true si falla su SQL. Exigir una asignación activa del
     * proceso en un perfil válido de la compañía y organización actuales.
     */
    private boolean hasAuthorizedRole(int clientId, int orgId, int userId, int processId)
            throws SQLException {
        Set<Integer> roles = new HashSet<>();
        for (RoleOption role : loginOptions.roles(userId, clientId, orgId))
            roles.add(role.getAdRoleId());
        if (roles.isEmpty()) return false;
        String sql = "SELECT DISTINCT a.AD_Role_ID FROM AD_Process_Access a "
                + "JOIN AD_User_Roles ur ON ur.AD_Role_ID=a.AD_Role_ID "
                + "JOIN AD_Role r ON r.AD_Role_ID=a.AD_Role_ID "
                + "WHERE a.AD_Process_ID=? AND ur.AD_User_ID=? AND r.AD_Client_ID=? "
                + "AND a.IsActive='Y' AND ur.IsActive='Y' AND r.IsActive='Y'";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, processId);
            ps.setInt(2, userId);
            ps.setInt(3, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) if (roles.contains(rs.getInt(1))) return true;
            }
        }
        return false;
    }

    private synchronized void checkAttempts(String key) throws ModelException {
        long now = System.currentTimeMillis();
        failures.entrySet().removeIf(e -> e.getValue().expires <= now);
        Attempts attempts = failures.get(key);
        if ((attempts != null && attempts.count >= MAX_FAILURES)
                || (attempts == null && failures.size() >= MAX_TRACKED_USERS))
            throw new ModelException("Demasiados intentos de autorización. Aguarde un minuto y vuelva a intentarlo");
    }

    private synchronized void recordFailure(String key) {
        long now = System.currentTimeMillis();
        Attempts attempts = failures.get(key);
        if (attempts == null || attempts.expires <= now) {
            if (failures.size() >= MAX_TRACKED_USERS && attempts == null) return;
            attempts = new Attempts(now);
            failures.put(key, attempts);
        }
        attempts.count++;
    }
}
