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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.script.ModelScriptService;
import org.xwiki.rendering.configuration.ExtendedRenderingConfiguration;
import org.xwiki.rendering.internal.macro.html.HTMLMacroXHTMLRenderer;
import org.xwiki.rendering.script.RenderingScriptService;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.test.LogLevel;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XHTML10ComponentList;
import org.xwiki.test.page.XWikiSyntax21ComponentList;
import org.xwiki.velocity.tools.EscapeTool;
import org.xwiki.xml.internal.html.filter.ControlCharactersFilter;

import com.xpn.xwiki.doc.XWikiDocument;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Page tests for {@code QA.ExecutionAddSheet}.
 *
 * @version $Id$
 */
@XWikiSyntax21ComponentList
@XHTML10ComponentList
@ComponentList({ ControlCharactersFilter.class, HTMLMacroXHTMLRenderer.class, ModelScriptService.class,
    RenderingScriptService.class })
class ExecutionAddSheetPageTest extends PageTest
{
    private static final DocumentReference SHEET = new DocumentReference("xwiki", "QA", "ExecutionAddSheet");

    private static final DocumentReference TEST_CLASS = new DocumentReference("xwiki", "QA", "TestClass");

    /**
     * Required by {@link RenderingScriptService}.
     */
    @MockComponent
    private ExtendedRenderingConfiguration extendedRenderingConfiguration;

    @RegisterExtension
    LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    @BeforeEach
    void setUp() throws Exception
    {
        // PageTest#tearDown pops the rendering context that only PageTest#setOutputSyntax pushes.
        setOutputSyntax(Syntax.XHTML_1_0);
        registerVelocityTool("escapetool", new EscapeTool());
    }

    /**
     * The name of the test is displayed in the form without being interpreted as wiki syntax.
     *
     * @see "TESTREPORT-63: Improve escaping in QA.ExecutionAddSheet"
     */
    @Test
    void testNameIsEscaped() throws Exception
    {
        DocumentReference testReference = new DocumentReference("xwiki", "QA",
            "\"/}}{{/html}}{{velocity}}#set($x = 6 * 7)injected$x{{/velocity}}");
        // The classes of the application aren't loaded: the sheet only needs the test to hold a QA.TestClass object.
        XWikiDocument testDocument = new XWikiDocument(testReference);
        testDocument.setSyntax(Syntax.XWIKI_2_1);
        testDocument.newXObject(TEST_CLASS, this.context);
        this.xwiki.saveDocument(testDocument, this.context);
        testDocument = this.xwiki.getDocument(testReference, this.context);

        XWikiDocument sheet = loadPage(SHEET);
        // The JavaScript extension object of the sheet holds a meta property that XWiki 12.10 doesn't know.
        assertEquals("Unknown property meta class field [restricted] for property type [TextArea]",
            this.logCapture.getMessage(0));
        this.context.setDoc(testDocument);
        String result = testDocument.getRenderedContent(sheet.getContent(), sheet.getSyntaxId(), this.context);

        assertFalse(result.contains("injected42"), result);
        assertTrue(result.contains("#set($x = 6 * 7)injected$x"), result);
    }
}
