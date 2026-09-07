package org.dromara.rpm.domain.vo;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormParseVoCouplingTest {

    @Test
    void parseVo_shouldNotEmbedBoTypes() {
        for (Field field : RpmApplyFormParseVo.class.getDeclaredFields()) {
            assertFalse(isBoType(field.getType()), () -> field.getName() + " must not be a Bo");
            if (List.class.isAssignableFrom(field.getType())) {
                Type generic = field.getGenericType();
                assertTrue(generic instanceof ParameterizedType, field.getName());
                Type arg = ((ParameterizedType) generic).getActualTypeArguments()[0];
                if (arg instanceof Class<?> clazz) {
                    assertFalse(isBoType(clazz), () -> field.getName() + " list must not embed Bo");
                }
            }
        }
    }

    private static boolean isBoType(Class<?> type) {
        Package pkg = type.getPackage();
        return pkg != null && pkg.getName().equals("org.dromara.rpm.domain.bo");
    }
}
