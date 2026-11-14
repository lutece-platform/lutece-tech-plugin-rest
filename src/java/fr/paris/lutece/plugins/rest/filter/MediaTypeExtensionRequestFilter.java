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

import java.io.IOException;
import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.microprofile.config.ConfigProvider;

import fr.paris.lutece.plugins.rest.service.RestConstants;
import fr.paris.lutece.plugins.rest.service.mediatype.RestMediaTypes;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.ext.Provider;

/**
 * Maps the extension of the last path segment to a media type (e.g. /rest/items/1.json is handled as /rest/items/1 with Accept: application/json).<br/>
 * Default extensions are atom, xml, json and kml. Others are configured with the property rest.mediaTypeMapping (EXT1=MEDIA_TYPE1,EXT2=MEDIA_TYPE2).
 */
@Provider
@PreMatching
@Priority( Priorities.HEADER_DECORATOR )
public class MediaTypeExtensionRequestFilter implements ContainerRequestFilter
{
    private static final Logger LOGGER = LogManager.getLogger( RestConstants.REST_LOGGER );
    private static final String PROPERTY_MEDIA_TYPE_MAPPING = "rest.mediaTypeMapping";

    private final Map<String, MediaType> _mapExtensionToMediaType;

    /**
     * Constructor, reading the mapping from the configuration
     */
    public MediaTypeExtensionRequestFilter( )
    {
        this( ConfigProvider.getConfig( ).getOptionalValue( PROPERTY_MEDIA_TYPE_MAPPING, String.class ).orElse( StringUtils.EMPTY ) );
    }

    /**
     * Constructor
     * 
     * @param strMediaTypeMapping
     *            the specific mappings, as EXT1=MEDIA_TYPE1,EXT2=MEDIA_TYPE2
     */
    MediaTypeExtensionRequestFilter( String strMediaTypeMapping )
    {
        _mapExtensionToMediaType = buildMapping( strMediaTypeMapping );
    }

    /**
     * Gets the extension to media type mapping
     * 
     * @return the mapping
     */
    public Map<String, MediaType> getMediaTypeMapping( )
    {
        return Collections.unmodifiableMap( _mapExtensionToMediaType );
    }

    @Override
    public void filter( ContainerRequestContext requestContext ) throws IOException
    {
        URI uri = requestContext.getUriInfo( ).getRequestUri( );
        String strRawPath = uri.getRawPath( );
        if ( strRawPath == null )
        {
            return;
        }

        int nDot = strRawPath.lastIndexOf( '.' );
        if ( nDot <= strRawPath.lastIndexOf( '/' ) + 1 )
        {
            return;
        }

        MediaType mediaType = _mapExtensionToMediaType.get( strRawPath.substring( nDot + 1 ) );
        if ( mediaType == null )
        {
            return;
        }

        StringBuilder sbUri = new StringBuilder( );
        sbUri.append( uri.getScheme( ) ).append( "://" ).append( uri.getRawAuthority( ) ).append( strRawPath, 0, nDot );
        if ( uri.getRawQuery( ) != null )
        {
            sbUri.append( '?' ).append( uri.getRawQuery( ) );
        }

        requestContext.getHeaders( ).putSingle( HttpHeaders.ACCEPT, mediaType.toString( ) );
        requestContext.setRequestUri( URI.create( sbUri.toString( ) ) );
    }

    /**
     * Builds the mapping : default extensions, then the specific ones
     * 
     * @param strMediaTypeMapping
     *            the specific mappings, as EXT1=MEDIA_TYPE1,EXT2=MEDIA_TYPE2
     * @return the mapping
     */
    private static Map<String, MediaType> buildMapping( String strMediaTypeMapping )
    {
        Map<String, MediaType> mapExtensionToMediaType = new HashMap<>( );

        // map default ".extension" to MediaType
        mapExtensionToMediaType.put( "atom", MediaType.APPLICATION_ATOM_XML_TYPE );
        mapExtensionToMediaType.put( "xml", MediaType.APPLICATION_XML_TYPE );
        mapExtensionToMediaType.put( "json", MediaType.APPLICATION_JSON_TYPE );
        mapExtensionToMediaType.put( "kml", RestMediaTypes.APPLICATION_KML_TYPE );

        // add specific extensions
        for ( String strMapping : StringUtils.split( StringUtils.defaultString( strMediaTypeMapping ), ',' ) )
        {
            String strExtension = StringUtils.trim( StringUtils.substringBefore( strMapping, "=" ) );
            String strMediaType = StringUtils.trim( StringUtils.substringAfter( strMapping, "=" ) );

            if ( StringUtils.isBlank( strExtension ) || StringUtils.isBlank( strMediaType ) )
            {
                LOGGER.error( "Can't add media type mapping for extension : {}, mediatype : {}. Please check the property {}.", strExtension,
                        strMediaType, PROPERTY_MEDIA_TYPE_MAPPING );
                continue;
            }

            try
            {
                mapExtensionToMediaType.put( strExtension, MediaType.valueOf( strMediaType ) );
            }
            catch( IllegalArgumentException e )
            {
                LOGGER.error( "Can't add media type mapping for extension : {}, mediatype : {}. Please check the property {}.", strExtension,
                        strMediaType, PROPERTY_MEDIA_TYPE_MAPPING, e );
            }
        }

        return mapExtensionToMediaType;
    }
}
