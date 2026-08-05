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
package org.openhab.binding.mojelektro.internal.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.openhab.binding.mojelektro.internal.api.MojElektroQuantity.UnitKind;

/**
 * Unit tests for {@link MojElektroQuantity} unit-kind resolution.
 * <p>
 * Avoids constructing {@link org.openhab.core.library.types.QuantityType} so the
 * suite does not need the Indriya UoM implementation on the test classpath.
 *
 * @author Ziga - Initial contribution
 */
public class MojElektroQuantityTest {

    @Test
    public void mapsKwhFromOpis() {
        assertEquals(UnitKind.KILOWATT_HOUR, MojElektroQuantity.kindFromOpis("Prejeta energija (A+) [kWh]"));
    }

    @Test
    public void mapsKvarhFromMojElektroSpelling() {
        assertEquals(UnitKind.KILOVAR_HOUR, MojElektroQuantity.kindFromOpis("Prejeta jalova energija (R+) [kVArh]"));
    }

    @Test
    public void mapsKwNotAsEnergy() {
        assertEquals(UnitKind.KILOWATT, MojElektroQuantity.kindFromOpis("Prejeta moč (P+) [kW]"));
    }

    @Test
    public void mapsKvarFromMojElektroSpelling() {
        assertEquals(UnitKind.KILOVAR, MojElektroQuantity.kindFromOpis("Prejeta jalova moč (Q+) [kVAr]"));
    }

    @Test
    public void rejectsUnknownUnit() {
        assertThrows(IllegalArgumentException.class, () -> MojElektroQuantity.kindFromOpis("no unit here"));
    }
}
