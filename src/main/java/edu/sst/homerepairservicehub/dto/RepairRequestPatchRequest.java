package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

// A field that is not sent stays null here, so the service leaves it unchanged.
// A field that is sent as null is rejected by Nulls.FAIL.
public class RepairRequestPatchRequest {

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 2, max = 100, message = "Title must be between 2 and 100 characters")
    private String title;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters")
    private String description;

    @JsonSetter(nulls = Nulls.FAIL)
    @Size(max = 10, message = "There can be at most 10 tags")
    private List<@NotBlank(message = "Tag must not be blank") @Size(max = 40, message = "Tag must be at most 40 characters") String> tags;

    @JsonSetter(nulls = Nulls.FAIL)
    @Positive(message = "Owner ID must be a positive number")
    private Long ownerId;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? null : title.trim();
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

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
