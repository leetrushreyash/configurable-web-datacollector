package com.project.web_scraper.model;

import java.util.List;

import org.jsoup.nodes.Element;

public class ParsedDocument {
       private final Element element;

       public ParsedDocument(Element element) {
              this.element = element;
       }

       public List<String> select(String cssSelector) {
              return element.select(cssSelector)
                            .stream()
                            .map(e -> e.text())
                            .toList();
       }

       public List<ParsedDocument> selectElements(String cssSelector) {
              if (cssSelector == null || cssSelector.isBlank()) {
                     return List.of(this);
              }
              return element.select(cssSelector)
                            .stream()
                            .map(e -> new ParsedDocument(e))
                            .toList();
       }
}
