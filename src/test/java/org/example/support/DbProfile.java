package org.example.support;

import org.springframework.test.context.ActiveProfilesResolver;

/** test.db sistem özelliğine göre h2 (varsayılan) veya postgres profilini seçer. */
public class DbProfile implements ActiveProfilesResolver {
    @Override
    public String[] resolve(Class<?> testClass) {
        return new String[]{System.getProperty("test.db", "h2")};
    }
}
