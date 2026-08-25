package com.cloudvandana.crud.dto;

import java.util.List;

public class FieldDto {
    private String name;
    private String label;
    private String type;
    private boolean required;
    private boolean updateable;
    private boolean createable;
    private List<PicklistValueDto> picklistValues;

    public FieldDto() {}

    public FieldDto(String name, String label, String type, boolean required,
                     boolean updateable, boolean createable, List<PicklistValueDto> picklistValues) {
        this.name = name;
        this.label = label;
        this.type = type;
        this.required = required;
        this.updateable = updateable;
        this.createable = createable;
        this.picklistValues = picklistValues;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }

    public boolean isUpdateable() { return updateable; }
    public void setUpdateable(boolean updateable) { this.updateable = updateable; }

    public boolean isCreateable() { return createable; }
    public void setCreateable(boolean createable) { this.createable = createable; }

    public List<PicklistValueDto> getPicklistValues() { return picklistValues; }
    public void setPicklistValues(List<PicklistValueDto> picklistValues) { this.picklistValues = picklistValues; }

    public record PicklistValueDto(String label, String value) {}
}
