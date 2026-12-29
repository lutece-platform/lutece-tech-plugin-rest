/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.rest.filter;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.rest.service.RestConstants;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;

/**
 * The log of the REST calls gives the method, the path and the names of the headers, never a value nor a body
 */
public class LuteceJerseyLoggingFilterTest
{
    private static final String PROPERTY_ACTIVATED = "rest.log.activated";

    @SuppressWarnings( "unchecked" )
    private static <T> T stub( Class<T> type, Map<String, Object> mapAnswers )
    {
        return (T) Proxy.newProxyInstance( type.getClassLoader( ), new Class<?> [ ] { type }, ( proxy, method, args ) -> {
            Object answer = mapAnswers.get( method.getName( ) );
            return answer == null && method.getReturnType( ) == boolean.class ? Boolean.FALSE : answer;
        } );
    }

    @Test
    public void testNoValueNorBody( ) throws Exception
    {
        MultivaluedHashMap<String, String> headers = new MultivaluedHashMap<>( );
        headers.add( "Authorization", "Bearer canary-token" );
        headers.add( "Cookie", "canary-cookie" );
        UriInfo uri = stub( UriInfo.class, Map.of( "getBaseUri", URI.create( "http://localhost/rest/" ), "getPath", "form/3" ) );
        ContainerRequestContext request = stub( ContainerRequestContext.class,
                Map.of( "getMethod", "POST", "getUriInfo", uri, "getSecurityContext", stub( SecurityContext.class, Map.of( ) ), "getHeaders", headers,
                        "hasEntity", true, "getLength", 11, "getEntityStream",
                        new ByteArrayInputStream( "{\"a\":\"canary-body\"}".getBytes( StandardCharsets.UTF_8 ) ) ) );
        ContainerResponseContext response = stub( ContainerResponseContext.class,
                Map.of( "getStatus", 500, "getStringHeaders", headers, "getEntity", "canary-response" ) );
        ContainerResponseContext responseOk = stub( ContainerResponseContext.class,
                Map.of( "getStatus", 200, "getStringHeaders", headers, "getEntity", "canary-response" ) );
        System.setProperty( PROPERTY_ACTIVATED, "true" );
        List<String> listMessages = new java.util.concurrent.CopyOnWriteArrayList<>( );
        org.apache.logging.log4j.core.Logger logger = (org.apache.logging.log4j.core.Logger) org.apache.logging.log4j.LogManager.getLogger( RestConstants.REST_LOGGER );
        org.apache.logging.log4j.Level level = logger.getLevel( );
        org.apache.logging.log4j.core.appender.AbstractAppender appender = new org.apache.logging.log4j.core.appender.AbstractAppender( "logContent", null, null,
                true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY )
        {
            @Override
            public void append( org.apache.logging.log4j.core.LogEvent event )
            {
                listMessages.add( event.getMessage( ).getFormattedMessage( ) + " " + event.getThrown( ) );
            }
        };
        appender.start( );
        logger.addAppender( appender );
        logger.setLevel( org.apache.logging.log4j.Level.ALL );
        try
        {
            LuteceJerseyLoggingFilter filter = new LuteceJerseyLoggingFilter( );
            filter.filter( request );
            filter.filter( request, response );
            filter.filter( request, responseOk );
        }
        finally
        {
            logger.removeAppender( appender );
            logger.setLevel( level );
            appender.stop( );
        }
        System.clearProperty( PROPERTY_ACTIVATED );
        String strLog = listMessages.toString( );
        assertTrue( strLog.contains( "Method: POST" ) && strLog.contains( "Path: form/3" ) && strLog.contains( "Status: 500" ), strLog );
        assertTrue( strLog.contains( "Authorization" ) && strLog.contains( "Cookie" ), strLog );
        assertTrue( !strLog.contains( "canary" ), strLog );
        assertTrue( listMessages.stream( ).noneMatch( s -> s.contains( "\n" ) ), "one line for each response" );
    }
}
