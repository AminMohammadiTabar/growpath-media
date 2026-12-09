package com.example.videokyc.dms.config;

import com.example.videokyc.dms.domain.FileOwnerType;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DmsSecurityPropertiesTest {
    @Test
    void inactiveClientsWithoutPasswordAreSkippedAndValidOnesNormalizeSubsystems() {
        var props = new DmsSecurityProperties();
        var inactive = new DmsSecurityProperties.ServiceClientProperties();
        inactive.setUsername("unused-client");
        inactive.setPassword("");

        var active = new DmsSecurityProperties.ServiceClientProperties();
        active.setUsername("billing-service");
        active.setPassword("secret-password");
        active.setAllowedSubsystems(Set.of("billing", " invoicing "));

        props.setServiceClients(Map.of("inactive", inactive, "billing", active));

        var resolved = props.resolveActiveServiceClients();
        assertEquals(1, resolved.size());
        var client = resolved.get("billing-service");
        assertNotNull(client);
        assertEquals(Set.of("BILLING", "INVOICING"), client.allowedSubsystems());
        assertEquals(EnumSet.allOf(FileOwnerType.class), client.allowedOwnerTypes());
    }

    @Test
    void invalidSubsystemOrEmptyScopesFailClosed() {
        var props = new DmsSecurityProperties();
        var badSubsystem = new DmsSecurityProperties.ServiceClientProperties();
        badSubsystem.setUsername("billing-service");
        badSubsystem.setPassword("secret");
        badSubsystem.setAllowedSubsystems(Set.of("../AUTH"));
        props.setServiceClients(Map.of("bad", badSubsystem));

        assertThrows(IllegalStateException.class, props::resolveActiveServiceClients);

        badSubsystem.setAllowedSubsystems(Set.of("BILLING"));
        badSubsystem.setAllowedOwnerTypes(EnumSet.noneOf(FileOwnerType.class));
        assertThrows(IllegalStateException.class, props::resolveActiveServiceClients);
    }
}
