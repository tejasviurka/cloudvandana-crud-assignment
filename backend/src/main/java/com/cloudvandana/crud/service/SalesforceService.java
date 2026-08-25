package com.cloudvandana.crud.service;

import com.cloudvandana.crud.config.SalesforceProperties;
import com.cloudvandana.crud.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@Service
public class SalesforceService {

    private final RestTemplate restTemplate;
    private final SalesforceProperties props;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public SalesforceService(RestTemplate restTemplate, SalesforceProperties props) {
        this.restTemplate = restTemplate;
        this.props = props;
    }

    private HttpHeaders authHeaders(SalesforceSession session) {
        if (session == null || !session.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Not authenticated with Salesforce. Please log in.");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(session.getAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String apiBase(SalesforceSession session) {
        return session.getInstanceUrl() + "/services/data/" + props.getApiVersion();
    }

    public JsonNode describeObject(SalesforceSession session, String objectName) {
        String url = apiBase(session) + "/sobjects/" + objectName + "/describe";
        HttpEntity<Void> entity = new HttpEntity<>(authHeaders(session));
        ResponseEntity<JsonNode> resp = restTemplate.exchange(url, HttpMethod.GET, entity, JsonNode.class);
        return resp.getBody();
    }

    public JsonNode queryRecords(SalesforceSession session, String objectName, List<String> fields, int limit, int offset) {
        String soql = "SELECT Id, " + String.join(", ", fields)
                + " FROM " + objectName
                + " ORDER BY CreatedDate DESC"
                + " LIMIT " + limit + " OFFSET " + offset;

        // Build via UriComponentsBuilder (not manual URLEncoder + string concat) so the query
        // string is encoded exactly once — RestTemplate would otherwise double-encode a
        // pre-encoded "%20" etc. when it parses a plain url String.
        URI uri = UriComponentsBuilder.fromHttpUrl(apiBase(session) + "/query")
                .queryParam("q", soql)
                .build()
                .encode()
                .toUri();

        HttpEntity<Void> entity = new HttpEntity<>(authHeaders(session));
        ResponseEntity<JsonNode> resp = restTemplate.exchange(uri, HttpMethod.GET, entity, JsonNode.class);
        return resp.getBody();
    }

    public JsonNode createRecord(SalesforceSession session, String objectName, Map<String, Object> fieldValues) {
        String url = apiBase(session) + "/sobjects/" + objectName;
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(fieldValues, authHeaders(session));
        ResponseEntity<JsonNode> resp = restTemplate.exchange(url, HttpMethod.POST, entity, JsonNode.class);
        return resp.getBody();
    }

    public void updateRecord(SalesforceSession session, String objectName, String id, Map<String, Object> fieldValues) {
        // Salesforce's sobject PATCH returns 204 No Content; RestTemplate's exchange handles that fine.
        String url = apiBase(session) + "/sobjects/" + objectName + "/" + id;
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(fieldValues, authHeaders(session));
        restTemplate.exchange(url, HttpMethod.PATCH, entity, Void.class);
    }

    public void deleteRecord(SalesforceSession session, String objectName, String id) {
        String url = apiBase(session) + "/sobjects/" + objectName + "/" + id;
        HttpEntity<Void> entity = new HttpEntity<>(authHeaders(session));
        restTemplate.exchange(url, HttpMethod.DELETE, entity, Void.class);
    }
}
