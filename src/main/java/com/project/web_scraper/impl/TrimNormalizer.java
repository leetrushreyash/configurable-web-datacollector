package com.project.web_scraper.impl;

import org.springframework.stereotype.Service;

import com.project.web_scraper.core.DataNormalizer;

@Service
public class TrimNormalizer implements DataNormalizer {

    @Override
    public String normalize(String value) throws Exception {
        return value.trim();
    }

}
