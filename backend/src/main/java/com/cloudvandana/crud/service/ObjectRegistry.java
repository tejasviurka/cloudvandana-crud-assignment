package com.cloudvandana.crud.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Curated field whitelist per object. We intersect this with the org's live
 * describe() result, so it stays safe even if a particular org has customized
 * or removed fields. Each object ends up with between 5 and 10 fields, as
 * required by the assignment.
 */
public final class ObjectRegistry {

    public record ObjectDef(String apiName, String label, List<String> fields) {}

    private static final Map<String, ObjectDef> REGISTRY = new LinkedHashMap<>();

    static {
        REGISTRY.put("Account", new ObjectDef("Account", "Account", List.of(
                "Name", "Industry", "Phone", "Website", "AnnualRevenue", "BillingCity", "Type", "Description"
        )));
        REGISTRY.put("Opportunity", new ObjectDef("Opportunity", "Opportunity", List.of(
                "Name", "StageName", "Amount", "CloseDate", "Probability", "Type", "LeadSource", "Description"
        )));
        REGISTRY.put("Lead", new ObjectDef("Lead", "Lead", List.of(
                "FirstName", "LastName", "Company", "Email", "Phone", "Status", "LeadSource", "Title"
        )));
        REGISTRY.put("Contact", new ObjectDef("Contact", "Contact", List.of(
                "FirstName", "LastName", "Email", "Phone", "Title", "Department", "MailingCity", "LeadSource"
        )));
        REGISTRY.put("Case", new ObjectDef("Case", "Case", List.of(
                "Subject", "Status", "Priority", "Origin", "Type", "Reason", "Description"
        )));
    }

    private ObjectRegistry() {}

    public static Map<String, ObjectDef> all() {
        return REGISTRY;
    }

    public static ObjectDef get(String apiName) {
        return REGISTRY.get(apiName);
    }

    public static boolean isSupported(String apiName) {
        return REGISTRY.containsKey(apiName);
    }
}
