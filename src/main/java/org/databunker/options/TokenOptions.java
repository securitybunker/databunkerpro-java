package org.databunker.options;

import java.util.List;

/**
 * Token options class for token creation and management
 */
public class TokenOptions {
    private final Boolean unique;
    private final String slidingtime;
    private final String finaltime;
    private final List<String> tags;

    private TokenOptions(Builder builder) {
        this.unique = builder.unique;
        this.slidingtime = builder.slidingtime;
        this.finaltime = builder.finaltime;
        this.tags = builder.tags;
    }

    /**
     * Whether the token should be unique
     * @return The unique flag
     */
    public Boolean getUnique() {
        return unique;
    }

    /**
     * Sliding time period for the token
     * @return The sliding time as a string (e.g., "30d", "1h")
     */
    public String getSlidingtime() {
        return slidingtime;
    }

    /**
     * Absolute expiration time for the token
     * @return The final time as a string (e.g., "100d", "1h")
     */
    public String getFinaltime() {
        return finaltime;
    }

    /**
     * Tags to attach to the token
     * @return The tags
     */
    public List<String> getTags() {
        return tags;
    }

    /**
     * Builder class for TokenOptions
     */
    public static class Builder {
        private Boolean unique;
        private String slidingtime;
        private String finaltime;
        private List<String> tags;

        public Builder unique(Boolean unique) {
            this.unique = unique;
            return this;
        }

        public Builder slidingtime(String slidingtime) {
            this.slidingtime = slidingtime;
            return this;
        }

        public Builder finaltime(String finaltime) {
            this.finaltime = finaltime;
            return this;
        }

        public Builder tags(List<String> tags) {
            this.tags = tags;
            return this;
        }

        public TokenOptions build() {
            return new TokenOptions(this);
        }
    }

    /**
     * Creates a new builder for TokenOptions
     * @return A new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
}
