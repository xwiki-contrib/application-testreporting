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

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.io.IOUtils;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the version order of the {@code QA.LiveTableResults} and {@code QA.LiveTableResultsFullDetailed}
 * pages.
 *
 * @version $Id$
 */
class LiveTableResultsTest
{
    private static final Pattern FUNCTION_CALL = Pattern.compile("\\b(locate|trim)\\(");

    /**
     * Hibernate logs a HHH000174 warning when the arguments of a function call don't match the template of the
     * dialect, i.e. {@code locate(?1, ?2, ?3)} and {@code trim(?1 ?2 ?3 ?4)}. The start position of {@code locate} is
     * always 1 because the Oracle dialect ignores it.
     *
     * @see "TESTREPORT-57: Hibernate HHH000174 warnings flood the logs when sorting test LiveTables by an environment
     *      column"
     */
    @ParameterizedTest
    @ValueSource(strings = { "LiveTableResults", "LiveTableResultsFullDetailed" })
    void versionOrderMatchesHibernateFunctionTemplates(String page) throws Exception
    {
        String source;
        try (InputStream stream = getClass().getResourceAsStream("/QA/" + page + ".xml")) {
            source = IOUtils.toString(stream, StandardCharsets.UTF_8);
        }

        Matcher matcher = FUNCTION_CALL.matcher(source);
        assertTrue(matcher.find(), "No function call found in " + page);
        do {
            String call = getCall(source, matcher.start(), matcher.end());
            if ("locate".equals(matcher.group(1))) {
                assertTrue(call.endsWith(", 1)"), "Unexpected call: " + call);
            } else {
                assertTrue(call.startsWith("trim(both ' ' from "), "Unexpected call: " + call);
            }
        } while (matcher.find());
    }

    /**
     * @return the function call starting at the given position, up to its closing parenthesis
     */
    private String getCall(String source, int start, int argumentsStart)
    {
        int depth = 1;
        int end = argumentsStart;
        while (depth > 0) {
            assertFalse(end >= source.length(), "Unclosed call: " + source.substring(start));
            char c = source.charAt(end++);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            }
        }
        return source.substring(start, end);
    }
}
