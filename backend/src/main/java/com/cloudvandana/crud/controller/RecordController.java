package com.cloudvandana.crud.controller;

import com.cloudvandana.crud.dto.FieldDto;
import com.cloudvandana.crud.exception.ApiException;
import com.cloudvandana.crud.service.ObjectRegistry;
import com.cloudvandana.crud.service.SalesforceService;
import com.cloudvandana.crud.service.SalesforceSession;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/objects")
public class RecordController {

    private static final String SESSION_ATTR = "SF_SESSION";

    private final SalesforceService salesforceService;

    public RecordController(SalesforceService salesforceService) {
        this.salesforceService = salesforceService;
    }

    private SalesforceSession requireSession(HttpSession httpSession) {
        SalesforceSession sfSession = (SalesforceSession) httpSession.getAttribute(SESSION_ATTR);
        if (sfSession == null || !sfSession.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Not authenticated. Please log in with Salesforce.");
        }
        return sfSession;
    }

    // GET /api/objects -> list of supported objects for the dropdown
    @GetMapping
    public ResponseEntity<List<Map<String, String>>> listObjects(HttpSession httpSession) {
        requireSession(httpSession);
        List<Map<String, String>> result = new ArrayList<>();
        ObjectRegistry.all().forEach((key, def) ->
                result.add(Map.of("apiName", def.apiName(), "label", def.label())));
        return ResponseEntity.ok(result);
    }

    // GET /api/objects/{objectName}/fields
    // Dynamically cross-references our curated whitelist against the org's live describe()
    // so the UI only ever shows fields that actually exist and are accessible.
    @GetMapping("/{objectName}/fields")
    public ResponseEntity<Map<String, Object>> getFields(@PathVariable String objectName, HttpSession httpSession) {
        SalesforceSession sfSession = requireSession(httpSession);
        ObjectRegistry.ObjectDef def = ObjectRegistry.get(objectName);
        if (def == null) throw new ApiException(HttpStatus.NOT_FOUND, "Unknown object");

        JsonNode describe = salesforceService.describeObject(sfSession, objectName);
        Map<String, JsonNode> byName = new LinkedHashMap<>();
        describe.get("fields").forEach(f -> byName.put(f.get("name").asText(), f));

        List<FieldDto> fields = new ArrayList<>();
        for (String fieldName : def.fields()) {
            JsonNode f = byName.get(fieldName);
            if (f == null) continue; // field not present/visible in this org — skip it

            boolean nillable = f.path("nillable").asBoolean(true);
            boolean createable = f.path("createable").asBoolean(false);
            boolean updateable = f.path("updateable").asBoolean(false);
            boolean defaultedOnCreate = f.path("defaultedOnCreate").asBoolean(false);

            List<FieldDto.PicklistValueDto> picklistValues = new ArrayList<>();
            if (f.has("picklistValues")) {
                for (JsonNode pv : f.get("picklistValues")) {
                    if (pv.path("active").asBoolean(true)) {
                        picklistValues.add(new FieldDto.PicklistValueDto(
                                pv.get("label").asText(), pv.get("value").asText()));
                    }
                }
            }

            fields.add(new FieldDto(
                    f.get("name").asText(),
                    f.get("label").asText(),
                    f.get("type").asText(),
                    !nillable && createable && !defaultedOnCreate,
                    updateable,
                    createable,
                    picklistValues
            ));
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("objectName", objectName);
        response.put("label", def.label());
        response.put("fields", fields);
        return ResponseEntity.ok(response);
    }

    // GET /api/objects/{objectName}/records?offset=0&limit=20 -> pagination for infinite scroll
    @GetMapping("/{objectName}/records")
    public ResponseEntity<Map<String, Object>> getRecords(@PathVariable String objectName,
                                                            @RequestParam(defaultValue = "0") int offset,
                                                            @RequestParam(defaultValue = "20") int limit,
                                                            HttpSession httpSession) {
        SalesforceSession sfSession = requireSession(httpSession);
        ObjectRegistry.ObjectDef def = ObjectRegistry.get(objectName);
        if (def == null) throw new ApiException(HttpStatus.NOT_FOUND, "Unknown object");

        int safeLimit = Math.min(limit, 100);
        JsonNode result = salesforceService.queryRecords(sfSession, objectName, def.fields(), safeLimit, offset);

        int totalSize = result.get("totalSize").asInt();
        JsonNode records = result.get("records");
        int recordCount = records.size();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("records", records);
        response.put("totalSize", totalSize);
        response.put("hasMore", offset + recordCount < totalSize);
        return ResponseEntity.ok(response);
    }

    // POST /api/objects/{objectName}/records -> create
    @PostMapping("/{objectName}/records")
    public ResponseEntity<JsonNode> createRecord(@PathVariable String objectName,
                                                  @RequestBody Map<String, Object> fieldValues,
                                                  HttpSession httpSession) {
        SalesforceSession sfSession = requireSession(httpSession);
        if (!ObjectRegistry.isSupported(objectName)) throw new ApiException(HttpStatus.NOT_FOUND, "Unknown object");

        JsonNode result = salesforceService.createRecord(sfSession, objectName, fieldValues);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    // PATCH /api/objects/{objectName}/records/{id} -> update
    @PatchMapping("/{objectName}/records/{id}")
    public ResponseEntity<Map<String, Object>> updateRecord(@PathVariable String objectName,
                                                              @PathVariable String id,
                                                              @RequestBody Map<String, Object> fieldValues,
                                                              HttpSession httpSession) {
        SalesforceSession sfSession = requireSession(httpSession);
        if (!ObjectRegistry.isSupported(objectName)) throw new ApiException(HttpStatus.NOT_FOUND, "Unknown object");

        salesforceService.updateRecord(sfSession, objectName, id, fieldValues);
        return ResponseEntity.ok(Map.of("id", id, "success", true));
    }

    // DELETE /api/objects/{objectName}/records/{id}
    @DeleteMapping("/{objectName}/records/{id}")
    public ResponseEntity<Map<String, Object>> deleteRecord(@PathVariable String objectName,
                                                              @PathVariable String id,
                                                              HttpSession httpSession) {
        SalesforceSession sfSession = requireSession(httpSession);
        if (!ObjectRegistry.isSupported(objectName)) throw new ApiException(HttpStatus.NOT_FOUND, "Unknown object");

        salesforceService.deleteRecord(sfSession, objectName, id);
        return ResponseEntity.ok(Map.of("id", id, "success", true));
    }
}
