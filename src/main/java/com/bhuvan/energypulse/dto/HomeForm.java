package com.bhuvan.energypulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The "Add a home" form. A class, not a record, because th:field needs setters. */
public class HomeForm {

    @NotBlank(message = "Enter a name for this home.")
    @Size(max = 80, message = "Keep the name under 80 characters.")
    private String name;

    @Size(max = 80, message = "Keep the city under 80 characters.")
    private String city;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public HomeRequest toRequest() {
        return new HomeRequest(name, city);
    }
}
