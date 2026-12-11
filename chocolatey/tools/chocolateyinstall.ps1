$version = '5.2.9'

$packageArgs = @{
  packageName   = $env:ChocolateyPackageName
  unzipLocation = "$(Split-Path -parent $MyInvocation.MyCommand.Definition)"
  url           = "https://github.com/micronaut-projects/micronaut-starter/releases/download/v$version/mn-win-amd64-v$version.zip"
  checksum      = '3D85EAECFF9474F92728CBFC121CDD107904E3F9C86A6E421FB40BA22E7EF566'
  checksumType  = 'sha256'
}

Install-ChocolateyZipPackage @packageArgs
