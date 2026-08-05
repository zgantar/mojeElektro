/*
 * Copyright (c) 2010-2026 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.mojelektro.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Tests for JDBC/PostgreSQL table-name collision avoidance.
 *
 * @author Ziga - Initial contribution
 */
public class MojElektroHistoricStoreTest {

    private static final String PREFIX = "Metering_Point_Merilno_Mesto_Metering_Point_Channels_";

    @Test
    public void shortNamesNeedNoAlias() {
        assertNull(MojElektroHistoricStore.tableAliasFor("Aplus"));
    }

    @Test
    public void longPrejetaNamesGetDistinctAliases() {
        String energy = PREFIX + "Prejeta_15_minutna_delovna_energija_A";
        String power = PREFIX + "Prejeta_15_minutna_delovna_moc_P";
        assertTrue(energy.length() > MojElektroHistoricStore.PG_IDENTIFIER_LIMIT);
        assertTrue(power.length() > MojElektroHistoricStore.PG_IDENTIFIER_LIMIT);

        // Truncated PG identifiers collide:
        assertEquals(energy.substring(0, 63), power.substring(0, 63));

        String energyAlias = MojElektroHistoricStore.tableAliasFor(energy);
        String powerAlias = MojElektroHistoricStore.tableAliasFor(power);
        assertNotNull(energyAlias);
        assertNotNull(powerAlias);
        assertNotEquals(energyAlias, powerAlias);
        assertTrue(energyAlias.length() <= MojElektroHistoricStore.PG_IDENTIFIER_LIMIT);
        assertTrue(powerAlias.length() <= MojElektroHistoricStore.PG_IDENTIFIER_LIMIT);
    }

    @Test
    public void aliasIsStable() {
        String name = PREFIX + "Prejeta_15_minutna_delovna_moc_P";
        assertEquals(MojElektroHistoricStore.tableAliasFor(name), MojElektroHistoricStore.tableAliasFor(name));
    }
}
