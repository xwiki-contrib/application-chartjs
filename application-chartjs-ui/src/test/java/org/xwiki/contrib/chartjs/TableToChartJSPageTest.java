/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.chartjs;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.json.JSONObject;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.rendering.RenderingScriptServiceComponentList;
import org.xwiki.rendering.configuration.ExtendedRenderingConfiguration;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.rendering.wikimacro.internal.WikiMacroFactoryComponentClass;
import org.xwiki.test.page.HTML50ComponentList;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.test.page.XWikiSyntax21ComponentList;

import com.xpn.xwiki.doc.XWikiDocument;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.xwiki.test.page.WikiMacroSetup.loadWikiMacro;

/**
 * Test of the {@code tableToChartJS} macro defined in {@code XWiki.ChartJS.TableToChartJS}.
 *
 * @version $Id$
 */
@RenderingScriptServiceComponentList
@XWikiSyntax21ComponentList
@HTML50ComponentList
@WikiMacroFactoryComponentClass
class TableToChartJSPageTest extends PageTest
{
    private static final List<String> SPACE = List.of("XWiki", "ChartJS");

    @MockComponent
    private ExtendedRenderingConfiguration extendedRenderingConfiguration;

    @BeforeEach
    void setUp() throws Exception
    {
        loadWikiMacro(this, this.componentManager, new DocumentReference("xwiki", SPACE, "WebHome"));
        loadWikiMacro(this, this.componentManager, new DocumentReference("xwiki", SPACE, "TableToChartJS"));
    }

    static Stream<Arguments> dataSetLabels()
    {
        return Stream.of(
            Arguments.of(" dataSetLabel=\"1\"", 1),
            Arguments.of(" dataSetLabel=\"0\"", 0),
            Arguments.of(" dataSetLabel=\"1.7\"", 1),
            Arguments.of(" dataSetLabel=\"abc\"", JSONObject.NULL),
            Arguments.of("", JSONObject.NULL)
        );
    }

    @ParameterizedTest
    @MethodSource("dataSetLabels")
    void dataSetLabel(String parameter, Object expected) throws Exception
    {
        Document document = renderHTMLPage(createPage("{{tableToChartJS type=\"bar\" table=\"t\"" + parameter + "/}}"));

        JSONObject source = new JSONObject(document.selectFirst("canvas").attr("data-source"));
        assertEquals(expected, source.get("dataSetLabel"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "type", "options", "width", "height", "cssClass", "title", "id", "table" })
    void parameterValuePassedVerbatim(String parameter) throws Exception
    {
        // The options parameter is passed to the chartjs macro between single quotes, the others between double
        // quotes.
        String quote = "options".equals(parameter) ? "'" : "\"";
        String value = "a" + quote + "}}{{/chartjs}}**b**{{chartjs type=" + quote + "c";

        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("type", "bar");
        parameters.put("table", "t");
        parameters.put(parameter, value);

        Document document = renderHTMLPage(createPage(toMacroCall(parameters)));

        assertTrue(document.select("strong").isEmpty(), document.html());
        assertEquals(1, document.select("canvas").size(), document.html());
        assertEquals(value, getRenderedValue(document, parameter));
    }

    private String toMacroCall(Map<String, String> parameters)
    {
        StringBuilder content = new StringBuilder("{{tableToChartJS");
        parameters.forEach((name, value) -> content.append(' ').append(name).append("=\"")
            .append(value.replaceAll("([~\"])", "~$1")).append('"'));
        return content.append("/}}").toString();
    }

    private XWikiDocument createPage(String content) throws Exception
    {
        XWikiDocument document =
            this.xwiki.getDocument(new DocumentReference("xwiki", "Sandbox", "Chart"), this.context);
        document.setSyntax(Syntax.XWIKI_2_1);
        document.setContent(content);
        this.xwiki.saveDocument(document, this.context);
        return document;
    }

    private String getRenderedValue(Document document, String parameter)
    {
        Element canvas = document.selectFirst("canvas");
        switch (parameter) {
            case "type":
                return canvas.attr("data-type");
            case "options":
                return canvas.attr("data-options");
            case "cssClass":
                return document.selectFirst(".chart-container").attr("class")
                    .substring("chart-container ".length());
            case "title":
                return canvas.attr("aria-label");
            case "table":
                return new JSONObject(canvas.attr("data-source")).getString("table");
            default:
                return canvas.attr(parameter);
        }
    }
}
