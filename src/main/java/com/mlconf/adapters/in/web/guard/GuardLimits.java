package com.mlconf.adapters.in.web.guard;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * How much one address can ask for before the guard steps in.
 * A whole warehouse often shares one address, so the limits leave room for a full shift scanning at once.
 */
@ConfigurationProperties("mlconf.guard")
public record GuardLimits(
        @DefaultValue("600") int readsPerMinute,
        @DefaultValue("900") int writesPerMinute,
        @DefaultValue("30") int sensitivePerMinute,
        @DefaultValue("40") int strikesToBlock,
        @DefaultValue("5") int loginFailuresPerVisitor,
        @DefaultValue("50") int loginFailuresPerAccount) {
}
