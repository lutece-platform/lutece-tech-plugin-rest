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
package fr.paris.lutece.plugins.rest.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.jboss.resteasy.mock.MockDispatcherFactory;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.jboss.resteasy.spi.Dispatcher;
import org.junit.jupiter.api.Test;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Tests the extension based media type mapping (e.g. /items/1.json) through a RESTEasy dispatcher
 */
public class MediaTypeExtensionRequestFilterTest
{
    @Path( "/items" )
    public static class ItemResource
    {
        @GET
        @Path( "{id}" )
        @Produces( MediaType.APPLICATION_JSON )
        public String getItemJson( @PathParam( "id" ) String strId )
        {
            return "{\"id\":\"" + strId + "\"}";
        }

        @GET
        @Path( "{id}" )
        @Produces( "text/csv" )
        public String getItemCsv( @PathParam( "id" ) String strId )
        {
            return "id\n" + strId;
        }

        @GET
        @Path( "{id}" )
        @Produces( MediaType.APPLICATION_XML )
        public String getItemXml( @PathParam( "id" ) String strId )
        {
            return "<item id=\"" + strId + "\"/>";
        }
    }

    private Dispatcher createDispatcher( )
    {
        Dispatcher dispatcher = MockDispatcherFactory.createDispatcher( );
        dispatcher.getRegistry( ).addPerRequestResource( ItemResource.class );
        dispatcher.getProviderFactory( ).registerProviderInstance( new MediaTypeExtensionRequestFilter( "csv=text/csv" ) );
        return dispatcher;
    }

    @Test
    public void testJsonExtension( ) throws Exception
    {
        MockHttpResponse response = new MockHttpResponse( );
        createDispatcher( ).invoke( MockHttpRequest.get( "/items/1.json" ), response );

        assertEquals( 200, response.getStatus( ) );
        assertEquals( "{\"id\":\"1\"}", response.getContentAsString( ) );
    }

    @Test
    public void testXmlExtensionWithQuery( ) throws Exception
    {
        MockHttpResponse response = new MockHttpResponse( );
        createDispatcher( ).invoke( MockHttpRequest.get( "/items/1.xml?lang=fr" ), response );

        assertEquals( 200, response.getStatus( ) );
        assertEquals( "<item id=\"1\"/>", response.getContentAsString( ) );
    }

    @Test
    public void testConfiguredExtension( ) throws Exception
    {
        MockHttpResponse response = new MockHttpResponse( );
        createDispatcher( ).invoke( MockHttpRequest.get( "/items/1.csv" ), response );

        assertEquals( 200, response.getStatus( ) );
        assertEquals( "id\n1", response.getContentAsString( ) );
    }

    @Test
    public void testUnknownExtensionIsKept( ) throws Exception
    {
        MockHttpResponse response = new MockHttpResponse( );
        createDispatcher( ).invoke( MockHttpRequest.get( "/items/a.b" ).accept( MediaType.APPLICATION_JSON ), response );

        assertEquals( 200, response.getStatus( ) );
        assertEquals( "{\"id\":\"a.b\"}", response.getContentAsString( ) );
    }

    @Test
    public void testInvalidConfiguredMappingIsIgnored( )
    {
        MediaTypeExtensionRequestFilter filter = new MediaTypeExtensionRequestFilter( "bad, =text/plain,txt=text/plain" );

        assertEquals( 5, filter.getMediaTypeMapping( ).size( ) );
        assertEquals( MediaType.TEXT_PLAIN_TYPE, filter.getMediaTypeMapping( ).get( "txt" ) );
    }
}
