#include <winsock2.h>
#include <stdio.h>
#include <fcntl.h>
#include <io.h>
int main(int c,char**v){WSADATA w;WSAStartup(0x202,&w);SOCKET s=socket(AF_INET,SOCK_STREAM,0);struct sockaddr_in a={0};a.sin_family=AF_INET;a.sin_port=htons(7788);a.sin_addr.s_addr=inet_addr("127.0.0.1");if(connect(s,(void*)&a,sizeof a))return 9;
char b[8192]="";for(int i=1;i<c;i++){strcat(b,v[i]);strcat(b,"\t");}strcat(b,"\n");send(s,b,strlen(b),0);setmode(1,O_BINARY);unsigned char r;if(recv(s,(char*)&r,1,0)!=1)return 9;int n;while((n=recv(s,b,sizeof b,0))>0){fwrite(b,1,n,stdout);fflush(stdout);}return r;}
