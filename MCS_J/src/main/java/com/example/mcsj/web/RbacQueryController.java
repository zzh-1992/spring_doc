package com.example.mcsj.web;

import com.example.mcsj.model.BucketRecord;
import com.example.mcsj.model.PersonOwnerRecord;
import com.example.mcsj.model.PersonaRecord;
import com.example.mcsj.service.RbacQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RbacQueryController {

    private final RbacQueryService queryService;

    public RbacQueryController(RbacQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/personas")
    public List<PersonaRecord> listPersonas(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String type) {
        return queryService.listPersonas(search, type);
    }

    @GetMapping("/personas/{name}")
    public PersonaRecord getPersona(@PathVariable String name) {
        return queryService.getPersona(name)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Persona not found: " + name));
    }

    @GetMapping("/personas/{name}/owner")
    public Map<String, String> getPersonaOwner(@PathVariable String name) {
        PersonaRecord persona = queryService.getPersona(name)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Persona not found: " + name));
        Map<String, String> result = new LinkedHashMap<>();
        result.put("persona", persona.name());
        result.put("owner", persona.owner());
        result.put("type", persona.type());
        return result;
    }

    @GetMapping("/personas/{name}/users")
    public List<PersonOwnerRecord> getUsersByPersona(@PathVariable String name) {
        if (queryService.getPersona(name).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Persona not found: " + name);
        }
        return queryService.listOwnersByPersona(name);
    }

    @GetMapping("/person-owners")
    public List<PersonOwnerRecord> listPersonOwners(@RequestParam(required = false) String search) {
        return queryService.listPersonOwners(search);
    }

    @GetMapping("/person-owners/{username}")
    public PersonOwnerRecord getPersonOwner(@PathVariable String username) {
        return queryService.getPersonOwner(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + username));
    }

    @GetMapping("/buckets")
    public List<BucketRecord> listBuckets(
            @RequestParam(required = false) String market,
            @RequestParam(required = false) String persona) {
        return queryService.listBuckets(market, persona);
    }

    @GetMapping("/buckets/{name}")
    public BucketRecord getBucket(@PathVariable String name) {
        return queryService.getBucket(name)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bucket not found: " + name));
    }
}
