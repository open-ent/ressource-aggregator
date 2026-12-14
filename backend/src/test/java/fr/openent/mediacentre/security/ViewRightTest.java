package fr.openent.mediacentre.security;

import org.entcore.common.user.UserInfos;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ViewRightTest {

    private static UserInfos user(Map<String, UserInfos.Function> functions) {
        UserInfos user = new UserInfos();
        user.setFunctions(functions);
        user.setAuthorizedActions(new java.util.ArrayList<>());
        return user;
    }

    @Test
    public void superAdminPassesWithoutWorkflowRight() {
        Map<String, UserInfos.Function> functions = new HashMap<>();
        functions.put("SUPER_ADMIN", new UserInfos.Function());
        assertTrue(ViewRight.isSuperAdmin(user(functions)));
    }

    @Test
    public void otherUsersDoNotGetThePassThrough() {
        Map<String, UserInfos.Function> functions = new HashMap<>();
        functions.put("ADMIN_LOCAL", new UserInfos.Function());
        assertFalse(ViewRight.isSuperAdmin(user(functions)));
        assertFalse(ViewRight.isSuperAdmin(user(null)));
        assertFalse(ViewRight.isSuperAdmin(null));
    }
}
