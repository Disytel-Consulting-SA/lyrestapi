package org.libertya.api.repository;

import lombok.RequiredArgsConstructor;
import org.openXpertya.model.PO;
import org.openXpertya.util.DB;
import org.openXpertya.util.Env;
import org.openXpertya.util.KeyNamePair;
import org.openXpertya.util.Login;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class LoginOptionsRepository {

    private final UserRepository users;

    public List<Map<String, Object>> retrieve(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty())
            return Collections.emptyList();

        String sql = "SELECT DISTINCT u.AD_User_ID, r.AD_Role_ID, c.AD_Client_ID, c.Name "
                + "FROM AD_User u JOIN AD_User_Roles ur ON ur.AD_User_ID=u.AD_User_ID "
                + "JOIN AD_Role r ON r.AD_Role_ID=ur.AD_Role_ID "
                + "JOIN AD_Client c ON c.AD_Client_ID=r.AD_Client_ID AND c.AD_Client_ID=u.AD_Client_ID "
                + "WHERE u.Name=? AND u.Password=? AND u.IsActive='Y' "
                + "AND ur.IsActive='Y' AND r.IsActive='Y' AND c.IsActive='Y' "
                + "ORDER BY c.Name, c.AD_Client_ID, u.AD_User_ID, r.AD_Role_ID";

        List<Object[]> candidates = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    candidates.add(new Object[]{rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getString(4)});
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error recuperando contextos de ingreso", e);
        }

        Map<Integer, Map<String, Object>> clients = new LinkedHashMap<>();
        Map<Integer, Map<Integer, Map<String, Object>>> organizations = new LinkedHashMap<>();
        for (Object[] candidate : candidates) {
            int userId = (Integer) candidate[0];
            int roleId = (Integer) candidate[1];
            int clientId = (Integer) candidate[2];
            String clientName = (String) candidate[3];
            for (KeyNamePair org : authorizedOrganizations(userId, roleId, clientId, clientName)) {
                // Confirmar la misma identidad y alcance que utilizará /token.
                Optional<PO> user = users.findUser(username, password, String.valueOf(clientId), String.valueOf(org.getKey()));
                if (!user.isPresent() || user.get().getID() != userId)
                    continue;
                Map<String, Object> client = clients.computeIfAbsent(clientId, id -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("ad_client_id", id);
                    item.put("name", clientName);
                    return item;
                });
                Map<Integer, Map<String, Object>> orgs = organizations.computeIfAbsent(clientId, id -> new LinkedHashMap<>());
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("ad_org_id", org.getKey());
                item.put("name", org.getName());
                orgs.putIfAbsent(org.getKey(), item);
                client.put("organizations", new ArrayList<>(orgs.values()));
            }
        }
        return new ArrayList<>(clients.values());
    }

    /** Reutiliza las reglas de ingreso de CORE sin modificar Ini ni el contexto global. */
    public List<KeyNamePair> authorizedOrganizations(int userId, int roleId, int clientId, String clientName) {
        Properties ctx = new Properties();
        ctx.putAll(Env.getCtx());
        Env.setContext(ctx, "#AD_User_ID", userId);
        Env.setContext(ctx, "#AD_Role_ID", roleId);
        Env.setContext(ctx, "#AD_Client_ID", clientId);
        KeyNamePair[] orgs = new Login(ctx).getOrgs(new KeyNamePair(clientId, clientName), false);
        return orgs == null ? Collections.emptyList() : Arrays.asList(orgs);
    }
}
