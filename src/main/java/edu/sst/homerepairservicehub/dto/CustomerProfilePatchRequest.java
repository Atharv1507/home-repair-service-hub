package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

// A field that is not sent stays null here, so the service leaves it unchanged.
// A field that is sent as null is rejected by Nulls.FAIL.
public class CustomerProfilePatchRequest {

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @JsonSetter(nulls = Nulls.FAIL)
    @Email(message = "Email must be a valid email address")
    @Size(min = 1, max = 254, message = "Email must be between 1 and 254 characters")
    private String email;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters")
    private String description;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(max = 10, message = "There can be at most 10 tags")
    private List<@NotBlank(message = "Tag must not be blank") @Size(max = 40, message = "Tag must be at most 40 characters") String> tags;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? null : name.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        if (tags == null) {
            this.tags = null;
            return;
        }
        this.tags = new ArrayList<>();
        for (String tag : tags) {
            this.tags.add(tag == null ? null : tag.trim());
        }
    }
}
