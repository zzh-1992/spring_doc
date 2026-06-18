package com.example.mcsj.data;

import com.example.mcsj.model.BucketRecord;
import com.example.mcsj.model.PersonOwnerRecord;
import com.example.mcsj.model.PersonaRecord;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Component
public class HardcodedRbacData {

    private final List<PersonaRecord> personas;
    private final List<PersonOwnerRecord> personOwners;
    private final List<BucketRecord> buckets;

    public HardcodedRbacData() {
        this.personas = List.of(
                new PersonaRecord(
                        1L,
                        "CCP_STORAGE_OPERATOR",
                        "BUCKET",
                        "Operate CCP production storage clusters",
                        "storage-ops@example.com",
                        List.of("artifacts-prod", "exports-prod"),
                        List.of()
                ),
                new PersonaRecord(
                        2L,
                        "CCP_BACKUP_VIEWER",
                        "BUCKET",
                        "Read-only backup buckets in CCP",
                        "backup-admin@example.com",
                        List.of("backup-prod", "archive-prod"),
                        List.of()
                ),
                new PersonaRecord(
                        3L,
                        "CLOUDBIAN_QA_UPLOAD",
                        "BUCKET",
                        "Upload to Cloudbian QA buckets",
                        "qa-storage@example.com",
                        List.of("temp-qa", "backup-qa-cn"),
                        List.of()
                ),
                new PersonaRecord(
                        4L,
                        "CLOUDBIAN_DATA_LAKE",
                        "BUCKET",
                        "Data lake access in Cloudbian market",
                        "data-platform@example.com",
                        List.of("data-lake-prod"),
                        List.of()
                ),
                new PersonaRecord(
                        5L,
                        "REPORTING_ANALYST",
                        "SCHEMA",
                        "Basic schemas for reporting",
                        "analytics-lead@example.com",
                        List.of(),
                        List.of("reports", "platform_core")
                ),
                new PersonaRecord(
                        6L,
                        "AUDIT_REVIEWER",
                        "SCHEMA",
                        "Basic audit and compliance schemas",
                        "audit-team@example.com",
                        List.of(),
                        List.of("audit_log", "api_logs")
                ),
                new PersonaRecord(
                        7L,
                        "DEVICE_ENGINEER",
                        "SCHEMA",
                        "Device schemas only",
                        "device-platform@example.com",
                        List.of(),
                        List.of("device_registry", "device_telemetry")
                ),
                new PersonaRecord(
                        8L,
                        "FULL_DATA_ANALYST",
                        "SCHEMA",
                        "Basic and device schemas",
                        "analytics-lead@example.com",
                        List.of(),
                        List.of("reports", "device_telemetry")
                )
        );

        this.personOwners = List.of(
                new PersonOwnerRecord(
                        1L,
                        "alice",
                        "Alice Chen",
                        "Storage Operations",
                        "alice@example.com",
                        List.of("CCP_STORAGE_OPERATOR")
                ),
                new PersonOwnerRecord(
                        2L,
                        "bob",
                        "Bob Wang",
                        "Audit & Compliance",
                        "bob@example.com",
                        List.of("AUDIT_REVIEWER")
                ),
                new PersonOwnerRecord(
                        3L,
                        "carol",
                        "Carol Li",
                        "Data Engineering",
                        "carol@example.com",
                        List.of("CLOUDBIAN_DATA_LAKE", "REPORTING_ANALYST")
                ),
                new PersonOwnerRecord(
                        4L,
                        "dave",
                        "Dave Zhang",
                        "QA Platform",
                        "dave@example.com",
                        List.of("CLOUDBIAN_QA_UPLOAD")
                ),
                new PersonOwnerRecord(
                        5L,
                        "eve",
                        "Eve Kumar",
                        "Backup Operations",
                        "eve@example.com",
                        List.of("CCP_BACKUP_VIEWER")
                ),
                new PersonOwnerRecord(
                        6L,
                        "frank",
                        "Frank Wu",
                        "Device Platform",
                        "frank@example.com",
                        List.of("DEVICE_ENGINEER", "FULL_DATA_ANALYST")
                )
        );

        this.buckets = List.of(
                bucket(
                        1L,
                        "artifacts-prod",
                        "CCP",
                        "HW",
                        "ccp-hw-2024",
                        "ccp-hw-prod-eu",
                        "PROD",
                        "general",
                        Set.of("CCP_STORAGE_OPERATOR")
                ),
                bucket(
                        2L,
                        "exports-prod",
                        "CCP",
                        "HW",
                        "ccp-hw-2024",
                        "ccp-hw-prod-eu",
                        "PROD",
                        "general",
                        Set.of("CCP_STORAGE_OPERATOR")
                ),
                bucket(
                        3L,
                        "backup-prod",
                        "CCP",
                        "GCP",
                        "ccp-gcp-backup",
                        "ccp-gcp-prod-us",
                        "PROD",
                        "backup",
                        Set.of("CCP_BACKUP_VIEWER")
                ),
                bucket(
                        4L,
                        "archive-prod",
                        "CCP",
                        "GCP",
                        "ccp-gcp-backup",
                        "ccp-gcp-prod-us",
                        "PROD",
                        "archive",
                        Set.of("CCP_BACKUP_VIEWER")
                ),
                bucket(
                        5L,
                        "temp-qa",
                        "Cloudbian",
                        "Cloudian",
                        "cloudbian-cloudian-prod",
                        "cloudbian-qa-cn",
                        "QA",
                        "temp",
                        Set.of("CLOUDBIAN_QA_UPLOAD")
                ),
                bucket(
                        6L,
                        "backup-qa-cn",
                        "Cloudbian",
                        "Cloudian",
                        "cloudbian-cloudian-prod",
                        "cloudbian-qa-cn",
                        "QA",
                        "backup",
                        Set.of("CLOUDBIAN_QA_UPLOAD")
                ),
                bucket(
                        7L,
                        "data-lake-prod",
                        "Cloudbian",
                        "Cloudian",
                        "cloudbian-cloudian-prod",
                        "cloudbian-prod-cn",
                        "PROD",
                        "data-lake",
                        Set.of("CLOUDBIAN_DATA_LAKE")
                )
        );
    }

    public List<PersonaRecord> listPersonas(String search, String type) {
        return personas.stream()
                .filter(persona -> matchesType(persona, type))
                .filter(persona -> matchesSearch(persona, search))
                .sorted(Comparator.comparing(PersonaRecord::name))
                .toList();
    }

    public Optional<PersonaRecord> getPersona(String name) {
        return personas.stream()
                .filter(persona -> persona.name().equalsIgnoreCase(name))
                .findFirst();
    }

    public List<PersonOwnerRecord> listPersonOwners(String search) {
        return personOwners.stream()
                .filter(owner -> matchesOwnerSearch(owner, search))
                .sorted(Comparator.comparing(PersonOwnerRecord::username))
                .toList();
    }

    public List<PersonOwnerRecord> listOwnersByPersona(String personaName) {
        return personOwners.stream()
                .filter(owner -> owner.personas().stream()
                        .anyMatch(persona -> persona.equalsIgnoreCase(personaName)))
                .sorted(Comparator.comparing(PersonOwnerRecord::username))
                .toList();
    }

    public Optional<PersonOwnerRecord> getPersonOwner(String username) {
        return personOwners.stream()
                .filter(owner -> owner.username().equalsIgnoreCase(username))
                .findFirst();
    }

    public List<BucketRecord> listBuckets(String market, String persona) {
        return buckets.stream()
                .filter(bucket -> matchesMarket(bucket, market))
                .filter(bucket -> matchesPersona(bucket, persona))
                .sorted(Comparator.comparing(BucketRecord::name))
                .toList();
    }

    public Optional<BucketRecord> getBucket(String name) {
        return buckets.stream()
                .filter(bucket -> bucket.name().equalsIgnoreCase(name))
                .findFirst();
    }

    public Optional<String> getPersonaBusinessOwner(String personaName) {
        return getPersona(personaName).map(PersonaRecord::owner);
    }

    private static BucketRecord bucket(
            Long id,
            String name,
            String market,
            String supplier,
            String contract,
            String cluster,
            String env,
            String type,
            Set<String> personas) {
        return new BucketRecord(id, name, market, supplier, contract, cluster, env, type, personas);
    }

    private static boolean matchesType(PersonaRecord persona, String type) {
        if (type == null || type.isBlank()) {
            return true;
        }
        return persona.type().equalsIgnoreCase(type.trim());
    }

    private static boolean matchesSearch(PersonaRecord persona, String search) {
        if (search == null || search.isBlank()) {
            return true;
        }
        String needle = search.trim().toLowerCase(Locale.ROOT);
        return persona.name().toLowerCase(Locale.ROOT).contains(needle)
                || persona.description().toLowerCase(Locale.ROOT).contains(needle)
                || persona.owner().toLowerCase(Locale.ROOT).contains(needle);
    }

    private static boolean matchesOwnerSearch(PersonOwnerRecord owner, String search) {
        if (search == null || search.isBlank()) {
            return true;
        }
        String needle = search.trim().toLowerCase(Locale.ROOT);
        return owner.username().toLowerCase(Locale.ROOT).contains(needle)
                || owner.displayName().toLowerCase(Locale.ROOT).contains(needle)
                || owner.department().toLowerCase(Locale.ROOT).contains(needle)
                || owner.email().toLowerCase(Locale.ROOT).contains(needle)
                || owner.personas().stream().anyMatch(persona -> persona.toLowerCase(Locale.ROOT).contains(needle));
    }

    private static boolean matchesMarket(BucketRecord bucket, String market) {
        if (market == null || market.isBlank()) {
            return true;
        }
        return bucket.market().equalsIgnoreCase(market.trim());
    }

    private static boolean matchesPersona(BucketRecord bucket, String persona) {
        if (persona == null || persona.isBlank()) {
            return true;
        }
        return bucket.personas().stream().anyMatch(name -> name.equalsIgnoreCase(persona.trim()));
    }
}
