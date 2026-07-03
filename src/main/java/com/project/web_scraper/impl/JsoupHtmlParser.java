package com.project.web_scraper.impl;

import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import com.project.web_scraper.core.HtmlParser;
import com.project.web_scraper.model.ParsedDocument;

@Service
public class JsoupHtmlParser implements HtmlParser {

    @Override
    public ParsedDocument parse(String html) {
        return new ParsedDocument(Jsoup.parse(html));
    }

}
