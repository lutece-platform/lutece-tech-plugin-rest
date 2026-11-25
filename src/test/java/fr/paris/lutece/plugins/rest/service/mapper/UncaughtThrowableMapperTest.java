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
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.jboss.resteasy.mock.MockDispatcherFactory;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.jboss.resteasy.spi.Dispatcher;
import org.junit.jupiter.api.Test;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Tests the {@link UncaughtThrowableMapper} through a RESTEasy dispatcher: an unexpected exception of a resource must not
 * reach the (possibly anonymous) caller.
 */
public class UncaughtThrowableMapperTest
{
    private static final String INTERNAL_DETAIL = "Cannot invoke \"java.util.List.stream()\" because \"this._listSecret\" is null";

    @Path( "/failing" )
    public static class FailingResource
    {
        @GET
        @Produces( MediaType.APPLICATION_JSON )
        public String get( )
        {
            throw new IllegalStateException( INTERNAL_DETAIL );
        }
    }

    @Test
    public void testUncaughtExceptionBodyIsGeneric( ) throws Exception
    {
        Dispatcher dispatcher = MockDispatcherFactory.createDispatcher( );
        dispatcher.getRegistry( ).addPerRequestResource( FailingResource.class );
        dispatcher.getProviderFactory( ).registerProvider( UncaughtThrowableMapper.class );

        MockHttpResponse response = new MockHttpResponse( );
        dispatcher.invoke( MockHttpRequest.get( "/failing" ), response );

        assertEquals( 500, response.getStatus( ) );
        String strBody = response.getContentAsString( );
        assertFalse( strBody.contains( "_listSecret" ), "the exception message must not be sent to the caller: " + strBody );
        assertEquals( GenericUncaughtExceptionMapper.ERROR_DURING_TREATMENT, strBody );
    }
}
