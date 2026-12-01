package com.urlshortener.controller;

import com.urlshortener.service.UrlService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Compact redirect route used by the short links shown in the UI.
 * The API equivalent lives at /api/urls/r/{shortCode}.
 */
@Controller
public class ShortLinkController {

    private final UrlService urlService;

    public ShortLinkController(UrlService urlService) {
        this.urlService = urlService;
    }

    @GetMapping("/r/{shortCode}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode) {
        return UrlController.redirectTo(urlService.trackClick(shortCode));
    }
}
