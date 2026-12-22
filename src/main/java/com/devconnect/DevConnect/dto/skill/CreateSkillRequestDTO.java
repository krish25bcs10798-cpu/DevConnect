package com.devconnect.DevConnect.dto.skill;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateSkillRequestDTO {

    @NotBlank(message = "Skill name is required and must not be blank")
    @Size(max = 100, message = "Skill name must not exceed 100 characters")
    private String name;

    @NotBlank(message = "Skill category is required and must not be blank")
    @Size(max = 100, message = "Skill category must not exceed 100 characters")
    private String category;

    public CreateSkillRequestDTO() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}
