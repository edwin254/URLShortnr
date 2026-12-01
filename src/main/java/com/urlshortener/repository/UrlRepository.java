package com.urlshortener.repository;

import com.urlshortener.entity.Url;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UrlRepository extends JpaRepository<Url, Long> {

    Optional<Url> findByShortUrl(String shortUrl);

    boolean existsByShortUrl(String shortUrl);

    @Query("""
            SELECT u FROM Url u
            WHERE u.longUrl = :longUrl
              AND ((:expirationTime IS NULL AND u.expirationTime IS NULL)
                   OR u.expirationTime = :expirationTime)
              AND (u.expirationTime IS NULL OR u.expirationTime > :now)
            ORDER BY u.id
            """)
    List<Url> findActiveByLongUrl(
            @Param("longUrl") String longUrl,
            @Param("expirationTime") Instant expirationTime,
            @Param("now") Instant now,
            Pageable pageable
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Url u
            SET u.noOfClicks = u.noOfClicks + 1
            WHERE u.shortUrl = :shortUrl
              AND (u.expirationTime IS NULL OR u.expirationTime > :now)
            """)
    int incrementClicks(
            @Param("shortUrl") String shortUrl,
            @Param("now") Instant now
    );
}
