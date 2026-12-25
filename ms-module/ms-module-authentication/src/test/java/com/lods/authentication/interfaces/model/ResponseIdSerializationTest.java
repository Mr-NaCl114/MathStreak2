package com.lods.authentication.interfaces.model;

import com.lods.authentication.interfaces.model.auth.MeResponse;
import com.lods.authentication.interfaces.model.permission.RoleResponse;
import com.lods.authentication.interfaces.model.permission.UserSummaryResponse;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseIdSerializationTest {

    private static final long SNOWFLAKE_ID = 123_456_789_012_345_678L;

    private final JsonMapper objectMapper = new JsonMapper();

    @Test
    void serializesOnlyEntityIdAndSubjectIdFieldsAsStrings() {
        MeResponse me = new MeResponse();
        me.setId(SNOWFLAKE_ID);
        me.setPermissionVersion(4);
        JsonNode meJson = objectMapper.valueToTree(me);
        assertThat(meJson.get("id").isString()).isTrue();
        assertThat(meJson.get("id").stringValue())
                .isEqualTo("123456789012345678");
        assertThat(meJson.get("permissionVersion").isNumber()).isTrue();

        RoleResponse role = new RoleResponse();
        role.setId(SNOWFLAKE_ID);
        role.setRoleLevel(20);
        JsonNode roleJson = objectMapper.valueToTree(role);
        assertThat(roleJson.get("id").stringValue())
                .isEqualTo("123456789012345678");
        assertThat(roleJson.get("roleLevel").isNumber()).isTrue();

        UserSummaryResponse user = new UserSummaryResponse();
        user.setId(SNOWFLAKE_ID);
        assertThat(objectMapper.valueToTree(user).get("id").stringValue())
                .isEqualTo("123456789012345678");
    }
}
