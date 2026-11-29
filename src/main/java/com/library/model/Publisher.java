package com.library.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A book publisher.
 */
public class Publisher {

    private Integer publisherId;
    private String name;
    private LocalDateTime createdAt;

    public Publisher() {
    }

    public Publisher(Integer publisherId, String name) {
        this.publisherId = publisherId;
        this.name = name;
    }

    public Integer getPublisherId() {
        return publisherId;
    }

    public void setPublisherId(Integer publisherId) {
        this.publisherId = publisherId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Publisher)) return false;
        Publisher publisher = (Publisher) o;
        if (publisherId == null || publisher.publisherId == null) return false;
        return publisherId.equals(publisher.publisherId);
    }

    @Override
    public int hashCode() {
        return publisherId != null ? Objects.hash(publisherId) : System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return "Publisher{publisherId=" + publisherId + ", name='" + name + "'}";
    }
}
