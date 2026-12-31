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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.apache.velocity.tools.generic.MathTool;
import org.apache.velocity.tools.generic.NumberTool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.invocation.InvocationOnMock;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.query.Query;
import org.xwiki.query.QueryExecutor;
import org.xwiki.query.internal.DefaultQuery;
import org.xwiki.query.internal.EscapeLikeParametersQuery;
import org.xwiki.query.internal.ScriptQuery;
import org.xwiki.query.script.QueryManagerScriptService;
import org.xwiki.query.xwql.internal.QueryTranslator;
import org.xwiki.query.xwql.internal.hql.XWQLtoHQLTranslator;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.script.service.ScriptService;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XWikiSyntax21ComponentList;

import com.xpn.xwiki.internal.store.hibernate.HibernateConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Page tests for {@code QA.LiveTableResultsFullDetailed}.
 *
 * @version $Id$
 */
@XWikiSyntax21ComponentList
@ComponentList({ HibernateConfiguration.class, XWQLtoHQLTranslator.class })
class LiveTableResultsFullDetailedPageTest extends PageTest
{
    private static final DocumentReference RESULTS =
        new DocumentReference("xwiki", "QA", "LiveTableResultsFullDetailed");

    private static final String FILTER = "QA.Some\\.Page_100%!";

    /**
     * The queries executed by the page, as they are sent to the database: first the count, then the data.
     */
    private final List<Query> executedQueries = new ArrayList<>();

    private QueryTranslator translator;

    private QueryExecutor queryExecutor;

    @BeforeEach
    void setUp() throws Exception
    {
        setOutputSyntax(Syntax.PLAIN_1_0);
        registerVelocityTool("stringtool", new StringUtils());
        registerVelocityTool("numbertool", new NumberTool());
        registerVelocityTool("mathtool", new MathTool());

        // The translation of the queries depends on the types of the properties.
        loadPage(new DocumentReference("xwiki", "QA", "ExecutionClass"));
        loadPage(new DocumentReference("xwiki", "QA", "ProductClass"));
        this.translator = this.componentManager.getInstance(QueryTranslator.class, Query.HQL);

        this.queryExecutor = mock(QueryExecutor.class);
        when(this.queryExecutor.execute(any())).thenAnswer(invocation -> {
            this.executedQueries.add(new EscapeLikeParametersQuery(invocation.getArgument(0)));
            return Collections.emptyList();
        });

        QueryManagerScriptService queryService = mock(QueryManagerScriptService.class);
        when(queryService.xwql(anyString())).thenAnswer(this::createQuery);
        this.componentManager.registerComponent(ScriptService.class, "query", queryService);

        this.context.setAction("get");
        this.request.put("outputSyntax", "plain");
        this.request.put("offset", "1");
        this.request.put("limit", "15");
        this.request.put("reqNo", "1");
    }

    private Query createQuery(InvocationOnMock invocation) throws Exception
    {
        DefaultQuery query =
            new DefaultQuery(this.translator.translate(invocation.getArgument(0)), Query.HQL, this.queryExecutor);
        return new ScriptQuery(query, this.componentManager);
    }

    /**
     * The special characters of the filter value are escaped with the escape character indicated in the query.
     *
     * @see "TESTREPORT-64: The environment filters don't find the values containing a backslash on all databases"
     */
    @ParameterizedTest
    @ValueSource(strings = { "application", "browser", "database", "servletContainer", "java", "distribution", "user" })
    void environmentFilterIsEscaped(String column) throws Exception
    {
        this.request.put(column, FILTER);
        // The most complex query.
        this.request.put("sort", "product");

        renderPage(RESULTS);

        String parameter = "like" + StringUtils.capitalize(column);
        assertEquals(2, this.executedQueries.size());
        for (Query query : this.executedQueries) {
            // The statement needs to be read first: this is what finds the parameters to escape.
            String statement = query.getStatement();
            assertTrue(statement.contains("LIKE :" + parameter + " ESCAPE '!'"), statement);
            assertEquals(Collections.singletonMap(parameter, "%qa.some\\.page!_100!%!!%"), query.getNamedParameters());
        }
    }

    /**
     * The test filter is an exact match, so its value is used as is.
     *
     * @see "TESTREPORT-64: The environment filters don't find the values containing a backslash on all databases"
     */
    @Test
    void testFilterIsNotEscaped() throws Exception
    {
        this.request.put("test", FILTER);

        renderPage(RESULTS);

        assertEquals(2, this.executedQueries.size());
        for (Query query : this.executedQueries) {
            assertEquals(Collections.singletonMap("testbind", FILTER), query.getNamedParameters());
        }
    }
}
