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

import java.math.BigDecimal;

import javax.measure.MetricPrefix;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.unit.Units;

/**
 * Builds {@link QuantityType} values from MojElektro reading descriptions.
 * <p>
 * Uses {@link Units} constants (labels {@code kvarh}/{@code kvar}) instead of
 * MojElektro spelling {@code kVArh}/{@code kVAr}, which
 * {@link QuantityType#valueOf(String)} does not parse.
 *
 * @author Ziga - Initial contribution
 */
@NonNullByDefault
public final class MojElektroQuantity {

    /**
     * Unit kind inferred from a MojElektro {@code opis} string.
     */
    public enum UnitKind {
        KILOWATT_HOUR,
        KILOVAR_HOUR,
        KILOWATT,
        KILOVAR
    }

    private MojElektroQuantity() {
    }

    /**
     * Infer the physical unit from a reading-type description.
     *
     * @param opis reading-type description containing a unit hint
     * @return resolved unit kind
     * @throws IllegalArgumentException if no supported unit is found
     */
    public static UnitKind kindFromOpis(String opis) {
        if (opis.contains("kWh")) {
            return UnitKind.KILOWATT_HOUR;
        }
        if (opis.contains("kVArh") || opis.contains("kvarh")) {
            return UnitKind.KILOVAR_HOUR;
        }
        // Check kW after kWh so "kWh" is not treated as power
        if (opis.contains("kW")) {
            return UnitKind.KILOWATT;
        }
        if (opis.contains("kVAr") || opis.contains("kvar")) {
            return UnitKind.KILOVAR;
        }
        throw new IllegalArgumentException("Unsupported unit in reading description: " + opis);
    }

    /**
     * Convert an API numeric string using the unit embedded in {@code opis}.
     *
     * @param value numeric string from the API (e.g. {@code 0.123})
     * @param opis reading-type description containing a unit hint
     * @return quantity for the linked Number:Energy / Number:Power item
     * @throws NumberFormatException if {@code value} is not numeric
     * @throws IllegalArgumentException if no supported unit is found in {@code opis}
     */
    public static QuantityType<?> fromReading(String value, String opis) {
        BigDecimal amount = new BigDecimal(value.trim());
        return switch (kindFromOpis(opis)) {
            case KILOWATT_HOUR -> new QuantityType<>(amount, Units.KILOWATT_HOUR);
            case KILOVAR_HOUR -> new QuantityType<>(amount, Units.KILOVAR_HOUR);
            case KILOWATT -> new QuantityType<>(amount, MetricPrefix.KILO(Units.WATT));
            case KILOVAR -> new QuantityType<>(amount, Units.KILOVAR);
        };
    }
}
