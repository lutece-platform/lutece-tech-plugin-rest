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
package fr.paris.lutece.plugins.rest.filter;

import fr.paris.lutece.util.http.LogFacts;
import fr.paris.lutece.util.http.RefusalLineLimit;
import fr.paris.lutece.util.http.SecurityUtil;
import java.io.IOException;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;

import fr.paris.lutece.plugins.rest.service.RestConstants;
import fr.paris.lutece.plugins.rest.service.RestRequestAuthenticator;
import fr.paris.lutece.util.signrequest.RequestAuthenticator;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION)
public class RestAuthenticatorRequestFilter implements ContainerRequestFilter 
{

    private static final Logger LOGGER = LogManager.getLogger( RestConstants.REST_LOGGER );
    private static final Logger SECURITY_LOGGER = LogManager.getLogger( "lutece.security" );
    private static final int MAX_SEGMENTS = 4;
    private static final Pattern PATTERN_IP = Pattern.compile( "[0-9A-Fa-f.:]{2,45}(%[A-Za-z0-9._-]{1,20})?" );
    private static final String SECURITY_ACTIVATED = "rest.security.activated";
    
    @Inject 
    private HttpServletRequest _httpRequest;
    
    @Inject
    @RestRequestAuthenticator
    private RequestAuthenticator _requestAuthenticator;

    private final Config _config;
    
    public RestAuthenticatorRequestFilter( ) {
        this._config = ConfigProvider.getConfig( );
    }
    
    @Override
    public void filter( ContainerRequestContext requestContext ) throws IOException
    {
        if ( _config.getOptionalValue( SECURITY_ACTIVATED, Boolean.class ).orElse( false ) )
        {
            if ( isRequestAuthenticated( _httpRequest ) )
            {
                if ( LOGGER.isDebugEnabled( ) )
                {
                    LOGGER.debug(
                            "LuteceRestAuthenticatorRequestFilter processing request : " + _httpRequest.getMethod( ) + " " + _httpRequest.getContextPath( )
                                    + _httpRequest.getServletPath( ) + _httpRequest.getPathInfo( ) );
                }
            }
            else
            {
                // same form and same limit as SecurityRefusalLog of the core, that this plugin does not depend on
                RefusalLineLimit.write( "access.denied", level -> SECURITY_LOGGER.log( level, "Request refused: event=access.denied reason=not_authenticated account=- ip={} target={}",
                        ( ) -> clientIp( SecurityUtil.getRealIp( _httpRequest ) ), ( ) -> target( _httpRequest.getRequestURI( ) ) ) );
                requestContext.abortWith( Response.status( Response.Status.UNAUTHORIZED ).build( ) );
            }
        }
    }
    
    /**
     * Gives the path of a call without what may name a person: its first segments only, and no segment with an e-mail address
     *
     * @param strUri
     *            the path of the request
     * @return the path to write
     */
    static String target( String strUri )
    {
        String [ ] segments = LogFacts.pathWithoutQuery( strUri ).split( "/" );
        StringBuilder sbTarget = new StringBuilder( );
        int nSegments = 0;

        for ( String strSegment : segments )
        {
            if ( strSegment.isEmpty( ) )
            {
                continue;
            }
            if ( nSegments++ == MAX_SEGMENTS )
            {
                return sbTarget.append( "/..." ).toString( );
            }
            sbTarget.append( '/' ).append( strSegment.contains( "@" ) || strSegment.contains( "%40" ) ? "?" : strSegment.replace( ' ', '_' ) );
        }

        return sbTarget.isEmpty( ) ? "-" : sbTarget.toString( );
    }

    /**
     * Gives the address to write in the security log
     *
     * @param strIp
     *            the address of the client, or null
     * @return the address, "-" when there is none, "invalid" for a value that has not the form of an address
     */
    static String clientIp( String strIp )
    {
        if ( strIp == null || strIp.isBlank( ) )
        {
            return "-";
        }
        return PATTERN_IP.matcher( strIp ).matches( ) ? strIp : "invalid";
    }

    private boolean isRequestAuthenticated(HttpServletRequest httpRequest) {
        return _requestAuthenticator.isRequestAuthenticated( httpRequest );
    }

}
