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
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.rendering.internal.macro.html.HTMLMacroXHTMLRenderer;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XHTML10ComponentList;
import org.xwiki.test.page.XWikiSyntax21ComponentList;
import org.xwiki.velocity.tools.EscapeTool;
import org.xwiki.xml.internal.html.filter.ControlCharactersFilter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Page tests for {@code QA.AddTest}.
 *
 * @version $Id$
 */
@XWikiSyntax21ComponentList
@XHTML10ComponentList
@ComponentList({ ControlCharactersFilter.class, HTMLMacroXHTMLRenderer.class })
class AddTestPageTest extends PageTest
{
    private static final DocumentReference ADD_TEST = new DocumentReference("xwiki", "QA", "AddTest");

    @BeforeEach
    void setUp() throws Exception
    {
        // PageTest#tearDown pops the rendering context that only PageTest#setOutputSyntax pushes.
        setOutputSyntax(Syntax.XHTML_1_0);
        registerVelocityTool("escapetool", new EscapeTool());
    }

    /**
     * The {@code spaceName} request parameter is displayed in the form as the value of the space input, without being
     * interpreted as wiki syntax.
     *
     * @see "TESTREPORT-62: Improve escaping in QA.AddTest"
     */
    @Test
    void spaceNameIsEscaped() throws Exception
    {
        this.request.put("spaceName", "\"/>{{/html}}{{velocity}}#set($x = 6 * 7)injected$x{{/velocity}}");

        String result = renderPage(ADD_TEST);

        assertFalse(result.contains("injected42"), result);
        assertTrue(result.contains("value=\"&#34;/&#62;&#123;&#123;/html}}&#123;&#123;velocity}}"
            + "#set($x = 6 * 7)injected$x&#123;&#123;/velocity}}\""), result);
    }
}
