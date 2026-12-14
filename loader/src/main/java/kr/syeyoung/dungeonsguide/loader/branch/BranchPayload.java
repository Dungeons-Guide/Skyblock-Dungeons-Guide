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

package kr.syeyoung.dungeonsguide.loader.branch;

import kr.syeyoung.dungeonsguide.loader.LoaderConfig;
import kr.syeyoung.dungeonsguide.loader.exceptions.InvalidSignatureException;
import kr.syeyoung.dungeonsguide.loader.source.SignatureValidator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record BranchPayload(String branch, int mandatory, boolean isDefault, long issued) {
    private static final Logger logger = LogManager.getLogger("DungeonsGuideLoader");
    private static final String HEADER = "dg-branch-manifest";

    public static BranchPayload of(String text) {
        String[] lines = text.split("\n", -1);
        if (!lines[0].equals(HEADER)) throw new IllegalArgumentException("Not a " + HEADER + " payload");
        Map<String, String> values = new HashMap<>();
        for (int i = 1; i < lines.length; i++) {
            int equals = lines[i].indexOf('=');
            if (equals == -1) throw new IllegalArgumentException("Malformed payload line: " + lines[i]);
            String key = lines[i].substring(0, equals);
            if (values.put(key, lines[i].substring(equals + 1)) != null) throw new IllegalArgumentException("Duplicate payload key: " + key);
        }

        String branch = values.get("branch");
        String mandatory = values.get("mandatory");
        String isDefault = values.get("default");
        if (branch == null || mandatory == null || isDefault == null) throw new IllegalArgumentException("The payload needs branch, mandatory and default");
        if (!isDefault.equals("true") && !isDefault.equals("false")) throw new IllegalArgumentException("default must be true or false: " + isDefault);
        int mandatoryVersion = Integer.parseInt(mandatory);
        if (mandatoryVersion < 0) throw new IllegalArgumentException("mandatory must not be negative: " + mandatory);
        return new BranchPayload(branch, mandatoryVersion, isDefault.equals("true"), values.containsKey("issued") ? Long.parseLong(values.get("issued")) : 0);
    }

    public static BranchPayload verify(UpdateBranch branch) throws InvalidSignatureException {
        JSONObject signed = branch.manifest().getJSONObject("signedPayload");
        String text = signed.getString("payload");
        SignatureValidator.getInstance().validate(text.getBytes(StandardCharsets.UTF_8), Update.Signature.of(signed), SignatureValidator.Usage.MANIFEST);
        BranchPayload payload = of(text);
        if (!payload.branch().equals(branch.key())) throw new InvalidSignatureException("The payload of " + payload.branch() + " was served for " + branch.key());
        return payload;
    }

    public static Map<String, BranchPayload> verifyAll(List<UpdateBranch> branches, LoaderConfig config) {
        Map<String, BranchPayload> verified = new HashMap<>();
        for (UpdateBranch branch : branches) {
            if (!branch.manifest().has("signedPayload")) continue;
            BranchPayload payload;
            try {
                payload = verify(branch);
            } catch (RuntimeException e) {
                logger.warn("Failed to verify the signed payload of {}", branch.key(), e);
                continue;
            }
            verified.put(branch.key(), payload);

            long storedIssued = -1;
            String stored = config.getBranchPayload(branch.key());
            if (stored != null) {
                try {
                    storedIssued = of(new JSONObject(stored).getString("payload")).issued();
                } catch (RuntimeException e) {
                    logger.warn("Replacing the unreadable stored payload of {}", branch.key(), e);
                }
            }
            if (payload.issued() > storedIssued) config.setBranchPayload(branch.key(), branch.manifest().getJSONObject("signedPayload").toString());
            if (payload.mandatory() > config.getMandatory(branch.key())) config.setMandatory(branch.key(), payload.mandatory());
        }
        config.save();
        return verified;
    }
}
