#! /bin/sh
#version=$(grep version $1 | grep -Eo '[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}')
#now_date=`date +"%Y%m%d%H%M%S" -d "+8 hour"`
#versionStr="\"version\": \"${version}.${now_date}\","
versionStr="\"version\": \"$2\","
sed -i '/version/c\'"${versionStr}" $1
