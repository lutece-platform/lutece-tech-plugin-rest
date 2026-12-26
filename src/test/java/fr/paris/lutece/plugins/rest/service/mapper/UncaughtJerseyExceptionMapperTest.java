/*
 * Copyright (c) 2002-2026, City of Paris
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
package fr.paris.lutece.plugins.rest.service.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.jboss.resteasy.mock.MockDispatcherFactory;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.jboss.resteasy.spi.Dispatcher;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.rest.service.RestConstants;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.InternalServerErrorException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;

/**
 * Tests the {@link GenericUncaughtJerseyExceptionMapper} through a RESTEasy dispatcher
 */
public class UncaughtJerseyExceptionMapperTest
{
    @Path( "/items" )
    public static class ItemResource
    {
        @GET
        @Produces( MediaType.APPLICATION_JSON )
        public String getItems( )
        {
            return "[]";
        }

        @GET
        @Path( "failure" )
        public String getFailure( )
        {
            throw new InternalServerErrorException( "canary-message", new IllegalStateException( "canary-cause" ) );
        }
    }

    @Test
    public void testMethodNotAllowedKeepsAllowHeader( ) throws Exception
    {
        Dispatcher dispatcher = MockDispatcherFactory.createDispatcher( );
        dispatcher.getRegistry( ).addPerRequestResource( ItemResource.class );
        dispatcher.getProviderFactory( ).registerProvider( UncaughtJerseyExceptionMapper.class );

        MockHttpRequest request = MockHttpRequest.delete( "/items" );
        MockHttpResponse response = new MockHttpResponse( );
        dispatcher.invoke( request, response );

        assertEquals( 405, response.getStatus( ) );
        Object allow = response.getOutputHeaders( ).getFirst( HttpHeaders.ALLOW );
        assertNotNull( allow, "the Allow header of the 405 response must be kept" );
        assertTrue( allow.toString( ).contains( "GET" ) );
    }

    /**
     * The message of the exception of an unknown resource holds the whole url
     */
    @Test
    public void testNoQueryNorMessageInTheLogs( ) throws Exception
    {
        Dispatcher dispatcher = MockDispatcherFactory.createDispatcher( );
        dispatcher.getRegistry( ).addPerRequestResource( ItemResource.class );
        dispatcher.getProviderFactory( ).registerProvider( UncaughtJerseyExceptionMapper.class );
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
            for ( String strUri : List.of( "/unknown?token=canary-token", "/items/failure?token=canary-token" ) )
            {
                dispatcher.invoke( MockHttpRequest.get( strUri ), new MockHttpResponse( ) );
            }
        }
        finally
        {
            logger.removeAppender( appender );
            logger.setLevel( level );
            appender.stop( );
        }
        assertEquals( 2, listMessages.size( ), listMessages.toString( ) );
        assertTrue( listMessages.get( 0 ).contains( "status 404 :: NotFoundException on the path /unknown" ), listMessages.toString( ) );
        assertTrue( listMessages.get( 1 ).contains( "status 500, InternalServerErrorException, cause java.lang.IllegalStateException, on the path /items/failure" ),
                listMessages.toString( ) );
        assertTrue( listMessages.stream( ).noneMatch( m -> m.contains( "canary" ) ), listMessages.toString( ) );
    }
}
