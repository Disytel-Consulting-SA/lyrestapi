package org.libertya.api.repository;

import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.openXpertya.model.MRole;
import org.openXpertya.util.DB;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Descubrimiento de formularios de AD_Form, independiente del cliente que los implemente. */
@Repository
public class FormOptionsRepository {
    public List<Map<String, Object>> retrieve(UserInfo info, String language) throws AuthException, SQLException {
        return retrieve(info, language, null);
    }

    /** Verifica acceso al formulario dentro del mismo árbol de menú que se lista al usuario. */
    public Map<String, Object> requireAuthorized(UserInfo info, int formId) throws AuthException, SQLException {
        List<Map<String, Object>> options = retrieve(info, null, formId);
        if (options.isEmpty()) throw new AuthException("Formulario no autorizado");
        return options.get(0);
    }

    private List<Map<String, Object>> retrieve(UserInfo info, String language, Integer formId) throws AuthException, SQLException {
        if (!info.hasRole()) throw new AuthException("Se requiere un perfil contextual");
        MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
        if (role == null) throw new AuthException("Perfil no disponible");
        String sql = "SELECT m.ad_menu_id, COALESCE(mt.name,m.name) AS name, f.ad_form_id, f.classname "
                + "FROM ad_menu m JOIN ad_form f ON f.ad_form_id=m.ad_form_id AND f.isactive='Y' "
                + "LEFT JOIN ad_menu_trl mt ON mt.ad_menu_id=m.ad_menu_id AND mt.ad_language=? "
                + "JOIN ad_treenodemm tn ON tn.node_id=m.ad_menu_id AND tn.ad_tree_id=COALESCE("
                + "(SELECT r.ad_tree_menu_id FROM ad_role r WHERE r.ad_role_id=?),"
                + "(SELECT ci.ad_tree_menu_id FROM ad_clientinfo ci JOIN ad_role r2 ON r2.ad_client_id=ci.ad_client_id WHERE r2.ad_role_id=?)) "
                + "WHERE m.isactive='Y' "
                + (formId == null ? "" : "AND f.ad_form_id=? ")
                + "ORDER BY COALESCE(mt.name,m.name), m.ad_menu_id";
        List<Map<String, Object>> result = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setString(1, language == null || language.trim().isEmpty() ? "es_AR" : language);
            ps.setInt(2, info.getRoleID());
            ps.setInt(3, info.getRoleID());
            if (formId != null) ps.setInt(4, formId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("ad_form_id");
                    Boolean access = role.getFormAccess(id);
                    if (access == null) continue;
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("ad_menu_id", rs.getInt("ad_menu_id"));
                    item.put("name", rs.getString("name"));
                    item.put("type", "form");
                    item.put("target_id", id);
                    item.put("classname", rs.getString("classname"));
                    item.put("read_only", !access);
                    result.add(item);
                }
            }
        }
        return result;
    }

}
