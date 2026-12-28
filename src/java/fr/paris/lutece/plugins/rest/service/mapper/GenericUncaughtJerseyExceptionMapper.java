/*
 * Copyright (c) 2002-2024, City of Paris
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

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import fr.paris.lutece.plugins.rest.service.RestConstants;
import fr.paris.lutece.util.http.LogFacts;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;

/**
 * Generic REST exception mapper, implementing {@link ExceptionMapper}, used to convert uncaught REST exceptions to a proper {@link Response} to
 * return.<br/>
 * To implement your own in a Lutece plugin or module using lutece-rest-plugin-rest, extend this class, annotate it with {@link jakarta.ws.rs.ext.Provider}.
 *
 * @param <T>
 *            The sub-class of {@link WebApplicationException} to catch
 * @param <E>
 *            The entity type wanted in the {@link Response}
 */
public abstract class GenericUncaughtJerseyExceptionMapper<T extends WebApplicationException, E> implements ExceptionMapper<T>
{
    private static final Logger LOGGER = LogManager.getLogger( RestConstants.REST_LOGGER );

    @Context
    private UriInfo _uriInfo;

    @Override
    public Response toResponse( final T exception )
    {
        final Response exResponse = exception.getResponse( );
        if ( exResponse.getStatusInfo( ).getFamily( ) == Response.Status.Family.CLIENT_ERROR )
        {
            // the request is wrong (unknown resource, method or media type): this is not an error of the application
            LOGGER.debug( "REST : request refused with the status {} :: {} on the path {}", exResponse.getStatus( ), exception.getClass( ).getSimpleName( ),
                    getPath( ) );
        }
        else
        {
            final Throwable cause = exception.getCause( );
            LOGGER.error( "REST : Uncaught REST exception occured :: status {}, {}, cause {}, on the path {}", exResponse.getStatus( ),
                    exception.getClass( ).getSimpleName( ), cause == null ? "none" : cause.getClass( ).getName( ), getPath( ) );
        }
        // keep the headers of the original response (e.g. Allow for a 405)
        return Response.status( exResponse.getStatus( ) ).replaceAll( exResponse.getHeaders( ) ).entity( this.getBody( exception ) )
                .type( exResponse.getMediaType( ) ).build( );
    }

    /**
     * The path of the request, without its query : the message of the exception, not logged, may hold the whole url
     *
     * @return the path for the logs
     */
    private String getPath( )
    {
        return LogFacts.pathWithoutQuery( _uriInfo == null ? null : _uriInfo.getPath( ) );
    }

    protected abstract E getBody( final T exception );
}
