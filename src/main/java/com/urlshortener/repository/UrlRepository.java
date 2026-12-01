package com.urlshortener.repository;

import com.urlshortener.entity.Url;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UrlRepository extends JpaRepository<Url, Long> {

    Optional<Url> findByShortUrl(String shortUrl);

    Optional<Url> findFirstByLongUrl(String longUrl);

    boolean existsByShortUrl(String shortUrl);

    @Modifying
    @Query("""
            UPDATE Url u
            SET u.noOfClicks = u.noOfClicks + 1
            WHERE u.shortUrl = :shortUrl
            """)
    int incrementClicks(@Param("shortUrl") String shortUrl);
}
