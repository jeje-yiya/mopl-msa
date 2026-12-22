CREATE TABLE contents (
                          id BINARY(16) NOT NULL,
                          type VARCHAR(20) NOT NULL,
                          title VARCHAR(255) NOT NULL,
                          description TEXT NOT NULL,
                          thumbnail_url TEXT NOT NULL,
                          rating_sum DECIMAL(19,2) NOT NULL DEFAULT 0,
                          review_count BIGINT NOT NULL DEFAULT 0,
                          average_rating DECIMAL(5,4)
                              GENERATED ALWAYS AS (
                                  CASE
                                      WHEN review_count = 0 THEN 0
                                      ELSE rating_sum / review_count
                                      END
                                  ) STORED NOT NULL,
                          source VARCHAR(30) NULL,
                          external_id VARCHAR(100) NULL,
                          created_at DATETIME(6) NOT NULL,
                          updated_at DATETIME(6) NOT NULL,
                          deleted_at DATETIME(6) NULL,

                          PRIMARY KEY (id),
                          CONSTRAINT uk_contents_external
                              UNIQUE (source, type, external_id),
                          CONSTRAINT ck_contents_rating_sum
                              CHECK (rating_sum >= 0),
                          CONSTRAINT ck_contents_review_count
                              CHECK (review_count >= 0),
                          CONSTRAINT ck_contents_external
                              CHECK (
                                  (source IS NULL AND external_id IS NULL)
                                      OR
                                  (source IS NOT NULL AND external_id IS NOT NULL)
                                  ),
                          INDEX idx_contents_average_rating (average_rating, id)
);

CREATE TABLE reviews (
                         id BINARY(16) NOT NULL,
                         content_id BINARY(16) NOT NULL,
                         author_id BINARY(16) NOT NULL,
                         text TEXT NOT NULL,
                         rating DECIMAL(3,2) NOT NULL,
                         created_at DATETIME(6) NOT NULL,
                         updated_at DATETIME(6) NOT NULL,

                         PRIMARY KEY (id),
                         CONSTRAINT fk_reviews_content
                             FOREIGN KEY (content_id) REFERENCES contents (id),
                         CONSTRAINT uk_reviews_content_author
                             UNIQUE (content_id, author_id),
                         CONSTRAINT ck_reviews_rating
                             CHECK (rating IN (1, 2, 3, 4, 5))
);

CREATE TABLE content_tags (
                              content_id BINARY(16) NOT NULL,
                              tag VARCHAR(100) NOT NULL,

                              PRIMARY KEY (content_id, tag),
                              CONSTRAINT fk_content_tags_content
                                  FOREIGN KEY (content_id) REFERENCES contents (id)
);