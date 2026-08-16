#!/usr/bin/env perl

use strict;
use warnings;
use IO::Socket::INET;

my ($host, $port, $password, @command_parts) = @ARGV;
die "usage: rcon.pl HOST PORT PASSWORD COMMAND\n"
    unless defined $host && defined $port && defined $password && @command_parts;

my $command = join ' ', @command_parts;
my $socket = IO::Socket::INET->new(
    PeerAddr => $host,
    PeerPort => $port,
    Proto => 'tcp',
    Timeout => 10,
) or die "cannot connect to RCON at $host:$port: $!\n";
$socket->autoflush(1);

sub packet {
    my ($request_id, $type, $body) = @_;
    return pack('l<l<l<', length($body) + 10, $request_id, $type)
        . $body . "\0\0";
}

sub read_exact {
    my ($length) = @_;
    my $buffer = '';
    while (length($buffer) < $length) {
        my $read = read($socket, my $chunk, $length - length($buffer));
        die "RCON connection closed early\n" unless defined $read && $read > 0;
        $buffer .= $chunk;
    }
    return $buffer;
}

sub read_packet {
    my $length = unpack('V', read_exact(4));
    die "invalid RCON packet length: $length\n" if $length < 10 || $length > 4_194_304;
    my $payload = read_exact($length);
    my ($request_id, $type) = unpack('l<l<', substr($payload, 0, 8));
    my $body = substr($payload, 8, $length - 10);
    return ($request_id, $type, $body);
}

print {$socket} packet(1, 3, $password);
my ($auth_id) = read_packet();
die "RCON authentication failed\n" if $auth_id == -1;

print {$socket} packet(2, 2, $command);
my ($response_id, undef, $response_body) = read_packet();
die "RCON command failed authentication\n" if $response_id == -1;
print $response_body, "\n";

close $socket;
