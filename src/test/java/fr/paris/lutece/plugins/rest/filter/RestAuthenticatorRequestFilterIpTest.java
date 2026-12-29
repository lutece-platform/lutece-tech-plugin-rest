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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Address of the client in the line of a refused call
 */
public class RestAuthenticatorRequestFilterIpTest
{
    @Test
    public void testOnlyAnAddressIsWritten( )
    {
        assertEquals( "10.1.2.3", RestAuthenticatorRequestFilter.clientIp( "10.1.2.3" ) );
        assertEquals( "fe80::1%eth0", RestAuthenticatorRequestFilter.clientIp( "fe80::1%eth0" ) );
        assertEquals( "-", RestAuthenticatorRequestFilter.clientIp( null ) );
        assertEquals( "-", RestAuthenticatorRequestFilter.clientIp( " " ) );
        assertEquals( "invalid", RestAuthenticatorRequestFilter.clientIp( "10.1.2.3 event=x" ) );
        assertEquals( "invalid", RestAuthenticatorRequestFilter.clientIp( "1".repeat( 60 ) ) );
    }

    @Test
    public void testThePathNamesNobody( )
    {
        assertEquals( "/lutece/rest/plugin/v1", RestAuthenticatorRequestFilter.target( "/lutece/rest/plugin/v1" ) );
        assertEquals( "/lutece/rest/plugin/v1/...", RestAuthenticatorRequestFilter.target( "/lutece/rest/plugin/v1/user/12?key=a" ) );
        assertEquals( "/rest/user/?", RestAuthenticatorRequestFilter.target( "/rest/user/a@b.fr" ) );
        assertEquals( "/rest/user/?", RestAuthenticatorRequestFilter.target( "/rest/user/a%40b.fr" ) );
    }
}
