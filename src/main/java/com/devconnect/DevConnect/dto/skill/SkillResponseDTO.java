package com.devconnect.DevConnect.dto.skill;

import com.devconnect.DevConnect.model.Skill;

public class SkillResponseDTO {

    private Long id;
    private String name;
    private String category;

    public SkillResponseDTO() {}

    public SkillResponseDTO(Long id, String name, String category) {
        this.id = id;
        this.name = name;
        this.category = category;
    }

    public static SkillResponseDTO from(Skill skill) {
        return new SkillResponseDTO(skill.getId(), skill.getName(), skill.getCategory());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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
