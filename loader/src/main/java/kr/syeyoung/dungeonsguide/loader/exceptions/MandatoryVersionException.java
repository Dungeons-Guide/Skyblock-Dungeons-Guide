/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2026  cyoung06 (syeyoung)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package kr.syeyoung.dungeonsguide.loader.exceptions;

import lombok.Getter;

@Getter
public class MandatoryVersionException extends DungeonsGuideLoadingException {
    private final String branch;
    private final int required;
    private final int current;

    public MandatoryVersionException(String branch, int required, int current) {
        super("Branch " + branch + " requires mandatory version " + required + " but this build is " + current);
        this.branch = branch;
        this.required = required;
        this.current = current;
    }
}
