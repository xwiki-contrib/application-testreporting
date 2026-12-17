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
package org.xwiki.contrib.testreporting;

import org.apache.velocity.tools.generic.NumberTool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.rendering.configuration.ExtendedRenderingConfiguration;
import org.xwiki.rendering.internal.syntax.SyntaxConverter;
import org.xwiki.rendering.script.RenderingScriptService;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.test.LogLevel;
import org.xwiki.test.annotation.AfterComponent;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XHTML10ComponentList;
import org.xwiki.test.page.XWikiSyntax21ComponentList;
import org.xwiki.velocity.tools.EscapeTool;
import org.xwiki.xml.internal.html.filter.ControlCharactersFilter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Page test for {@code QA.FixAppValue}.
 *
 * @version $Id$
 */
@XWikiSyntax21ComponentList
@XHTML10ComponentList
@ComponentList({
    // The HTML cleaner of the HTML macro needs this filter, missing from the PageComponentList of XWiki 12.10.
    ControlCharactersFilter.class,
    RenderingScriptService.class,
    SyntaxConverter.class
})
class FixAppValuePageTest extends PageTest
{
    private static final DocumentReference FIX_APP_VALUE = new DocumentReference("xwiki", "QA", "FixAppValue");

    private static final String INJECTED_WIKI_SYNTAX = "**injected**";

    private static final String INJECTED_RENDERING = "<strong>injected</strong>";

    @RegisterExtension
    LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    @AfterComponent
    void configureComponents() throws Exception
    {
        // Needed by the rendering script service, which the page uses to escape wiki syntax.
        this.componentManager.registerMockComponent(ExtendedRenderingConfiguration.class);
    }

    @BeforeEach
    void setUp() throws Exception
    {
        // PageTest pops the rendering context after each test, but leaves pushing it to the test.
        setOutputSyntax(Syntax.XHTML_1_0);
        registerVelocityTool("escapetool", new EscapeTool());
        registerVelocityTool("numbertool", new NumberTool());
    }

    @Test
    void searchFormEscapesTheStartAndLimitParameters() throws Exception
    {
        this.request.put("start", "{{/html}}" + INJECTED_WIKI_SYNTAX + "{{html}}");

        String result = renderPage(FIX_APP_VALUE);

        assertFalse(result.contains(INJECTED_RENDERING), result);
        assertTrue(result.contains(INJECTED_WIKI_SYNTAX), result);
    }

    @Test
    void updateReportEscapesTheUpdatedDocumentReference() throws Exception
    {
        // The update needs the programming right of the page's content author to reach the internal API.
        when(this.oldcore.getMockRightService().hasProgrammingRights(this.context)).thenReturn(true);
        String documentName = "Sandbox.]]" + INJECTED_WIKI_SYNTAX + "[[x";
        this.request.put("documentsToFix", documentName);

        String result = renderPage(FIX_APP_VALUE);

        assertFalse(result.contains(INJECTED_RENDERING), result);
        // The whole reference stays the target and the label of a single link.
        assertTrue(result.contains("\"><span class=\"wikigeneratedlinkcontent\">xwiki:" + documentName + "</span></a>"),
            result);
        // The update calls deprecated methods of the internal API: getDocument, getObjects and getPrefixedFullName.
        assertEquals(3, this.logCapture.size());
        for (int i = 0; i < 3; i++) {
            assertTrue(this.logCapture.getMessage(i).startsWith("Deprecated usage of"),
                this.logCapture.getMessage(i));
        }
    }
}
