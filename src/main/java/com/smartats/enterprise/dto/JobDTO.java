package com.smartats.enterprise.dto;

import jakarta.validation.constraints.NotBlank;

public class JobDTO {

    private Long id;

    @NotBlank
    private String title;

    private String description;

    private String requiredSkills;

    private Integer minExperience;

    private String location;

    private String employmentType;

    private String salaryRange;

    private Boolean active;

    public JobDTO() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(String requiredSkills) { this.requiredSkills = requiredSkills; }

    public Integer getMinExperience() { return minExperience; }
    public void setMinExperience(Integer minExperience) { this.minExperience = minExperience; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }

    public String getSalaryRange() { return salaryRange; }
    public void setSalaryRange(String salaryRange) { this.salaryRange = salaryRange; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
