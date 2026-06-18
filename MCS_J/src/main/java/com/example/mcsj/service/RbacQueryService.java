package com.example.mcsj.service;

import com.example.mcsj.data.HardcodedRbacData;
import com.example.mcsj.model.BucketRecord;
import com.example.mcsj.model.PersonOwnerRecord;
import com.example.mcsj.model.PersonaRecord;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RbacQueryService {

    private final HardcodedRbacData data;

    public RbacQueryService(HardcodedRbacData data) {
        this.data = data;
    }

    public List<PersonaRecord> listPersonas(String search, String type) {
        return data.listPersonas(search, type);
    }

    public Optional<PersonaRecord> getPersona(String name) {
        return data.getPersona(name);
    }

    public List<PersonOwnerRecord> listPersonOwners(String search) {
        return data.listPersonOwners(search);
    }

    public List<PersonOwnerRecord> listOwnersByPersona(String personaName) {
        return data.listOwnersByPersona(personaName);
    }

    public Optional<PersonOwnerRecord> getPersonOwner(String username) {
        return data.getPersonOwner(username);
    }

    public Optional<String> getPersonaBusinessOwner(String personaName) {
        return data.getPersonaBusinessOwner(personaName);
    }

    public List<BucketRecord> listBuckets(String market, String persona) {
        return data.listBuckets(market, persona);
    }

    public Optional<BucketRecord> getBucket(String name) {
        return data.getBucket(name);
    }
}
