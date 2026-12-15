/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2022  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.loader.source;

import kr.syeyoung.dungeonsguide.loader.branch.Update;
import kr.syeyoung.dungeonsguide.loader.exceptions.InvalidSignatureException;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.AsymmetricKey;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.*;
import java.security.spec.NamedParameterSpec;
import java.util.*;

public class SignatureValidator {
    @Getter
    @AllArgsConstructor
    public enum Usage {
        RELEASE("dg-release", "1.3.6.1.5.5.7.3.3"),
        MANIFEST("dg-manifest", "2.25.323445797764715714143620364584188325980");

        private final String policy;
        private final String extendedKeyUsage;
    }

    private static final Logger logger = LogManager.getLogger("DungeonsGuideLoader");
    private static final String[] PKI_URLS = {"https://pki.dungeons.guide/", "https://cdn.jsdelivr.net/gh/Dungeons-Guide/pki@main/"};

    private static SignatureValidator INSTANCE;

    public static synchronized SignatureValidator getInstance() {
        if (INSTANCE == null) INSTANCE = new SignatureValidator();
        return INSTANCE;
    }

    private final Path cacheDir = FabricLoader.getInstance().getGameDir().resolve(".dungeonsguide").resolve("pki");
    private X509Certificate root;
    private CertStore revocation;

    public synchronized void validate(byte[] data, Update.Signature signature, Usage usage) throws InvalidSignatureException {
        if (!usage.getPolicy().equals(signature.policy())) throw new InvalidSignatureException("Expected policy " + usage.getPolicy() + " but got " + signature.policy());
        try {
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            if (root == null) {
                try (InputStream in = SignatureValidator.class.getResourceAsStream("/root.pem")) {
                    root = (X509Certificate) factory.generateCertificate(in);
                }
            }
            if (revocation == null) revocation = loadRevocation(factory);

            List<X509Certificate> chain = factory.generateCertificates(new ByteArrayInputStream(signature.certificateChain().getBytes(StandardCharsets.UTF_8)))
                    .stream().map(certificate -> (X509Certificate) certificate).toList();
            if (chain.isEmpty()) throw new InvalidSignatureException("The certificate chain is empty");

            CertPathValidator validator = CertPathValidator.getInstance("PKIX");
            PKIXRevocationChecker checker = (PKIXRevocationChecker) validator.getRevocationChecker();
            checker.setOptions(EnumSet.of(PKIXRevocationChecker.Option.PREFER_CRLS, PKIXRevocationChecker.Option.NO_FALLBACK));
            PKIXParameters parameters = new PKIXParameters(Set.of(new TrustAnchor(root, null)));
            parameters.addCertPathChecker(checker);
            parameters.addCertStore(revocation);
            validator.validate(factory.generateCertPath(chain), parameters);

            X509Certificate leaf = chain.get(0);
            if (leaf.getBasicConstraints() != -1) throw new InvalidSignatureException(leaf.getSubjectX500Principal() + " is a CA");
            if (leaf.getKeyUsage() == null || !leaf.getKeyUsage()[0]) throw new InvalidSignatureException(leaf.getSubjectX500Principal() + " is not allowed to sign");
            if (!(leaf.getPublicKey() instanceof AsymmetricKey key && key.getParams() instanceof NamedParameterSpec spec && spec.getName().equals("ML-DSA-87")))
                throw new InvalidSignatureException(leaf.getSubjectX500Principal() + " does not hold an ML-DSA-87 key");
            for (X509Certificate certificate : chain) {
                List<String> usages = certificate.getExtendedKeyUsage();
                if (usages == null || !usages.contains(usage.getExtendedKeyUsage()))
                    throw new InvalidSignatureException(certificate.getSubjectX500Principal() + " is not allowed for " + usage.getPolicy());
            }

            Signature verifier = Signature.getInstance("ML-DSA");
            verifier.initVerify(leaf);
            verifier.update(data);
            if (!verifier.verify(Base64.getDecoder().decode(signature.signature()))) throw new InvalidSignatureException("DG SIGNATURE FORGED");
        } catch (GeneralSecurityException | IOException | IllegalArgumentException e) {
            throw new InvalidSignatureException(e);
        }
    }

    private CertStore loadRevocation(CertificateFactory factory) throws GeneralSecurityException, IOException {
        Files.createDirectories(cacheDir);

        X509Certificate signer = null;
        for (byte[] bytes : new byte[][]{fetch("crl-signer.pem"), readCache("crl-signer.pem")}) {
            if (bytes == null) continue;
            try {
                X509Certificate candidate = (X509Certificate) factory.generateCertificate(new ByteArrayInputStream(bytes));
                candidate.verify(root.getPublicKey());
                candidate.checkValidity();
                if (!candidate.getIssuerX500Principal().equals(root.getSubjectX500Principal())) continue;
                if (candidate.getBasicConstraints() != -1) continue;
                if (candidate.getKeyUsage() == null || !candidate.getKeyUsage()[6]) continue;
                signer = candidate;
                break;
            } catch (GeneralSecurityException e) {
                logger.warn("Rejected a CRL signer certificate", e);
            }
        }
        if (signer == null) throw new CertificateException("No valid CRL signer certificate");
        Files.write(cacheDir.resolve("crl-signer.pem"), signer.getEncoded());

        Map<String, X509CRL> crls = new HashMap<>();
        for (String name : List.of("root.crl", "crl.crl")) {
            PublicKey issuerKey = name.equals("root.crl") ? root.getPublicKey() : signer.getPublicKey();
            X509CRL newest = null;
            for (byte[] bytes : new byte[][]{fetch(name), readCache(name)}) {
                if (bytes == null) continue;
                try {
                    X509CRL candidate = (X509CRL) factory.generateCRL(new ByteArrayInputStream(bytes));
                    candidate.verify(issuerKey);
                    if (candidate.getNextUpdate() == null || !candidate.getNextUpdate().after(new Date())) continue;
                    if (newest == null || candidate.getThisUpdate().after(newest.getThisUpdate())) newest = candidate;
                } catch (GeneralSecurityException e) {
                    logger.warn("Rejected {}", name, e);
                }
            }
            if (newest == null) throw new CRLException("No current " + name);
            Files.write(cacheDir.resolve(name), newest.getEncoded());
            crls.put(name, newest);
        }
        if (crls.get("root.crl").isRevoked(signer)) throw new CertificateException("The CRL signer certificate is revoked");

        return CertStore.getInstance("Collection", new CollectionCertStoreParameters(List.of(crls.get("root.crl"), crls.get("crl.crl"), signer)));
    }

    private byte[] fetch(String name) {
        for (String url : PKI_URLS) {
            try {
                HttpURLConnection connection = (HttpURLConnection) URI.create(url + name).toURL().openConnection();
                connection.setConnectTimeout(3000);
                connection.setReadTimeout(15000);
                try (InputStream in = connection.getInputStream()) {
                    return in.readAllBytes();
                }
            } catch (IOException e) {
                logger.warn("Failed to fetch {}{}", url, name, e);
            }
        }
        return null;
    }

    private byte[] readCache(String name) throws IOException {
        Path cached = cacheDir.resolve(name);
        if (!Files.exists(cached)) return null;
        return Files.readAllBytes(cached);
    }
}
