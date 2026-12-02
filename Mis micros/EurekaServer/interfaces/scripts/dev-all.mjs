import {createServer} from 'vite';
import {fileURLToPath} from 'node:url';
import path from 'node:path';

const root=fileURLToPath(new URL('../',import.meta.url));
const servers=[];
let stopping;
function stop(code=0){
 stopping??=(async()=>{
  await Promise.allSettled(servers.map(server=>server.close()));
  process.exitCode=code;
 })();
 return stopping;
}
process.once('SIGINT',()=>void stop());
process.once('SIGTERM',()=>void stop());

try{
 for(const name of ['agenda','inscripciones','qr']){
  const server=await createServer({root:path.join(root,name),configFile:path.join(root,name,'vite.config.mjs')});
  servers.push(server);
  await server.listen();
  console.log(`\n${name.toUpperCase()}`);
  server.printUrls();
 }
 console.log('\nLas tres interfaces están listas. Ctrl+C detiene las tres.');
}catch(error){
 console.error('\nNo se pudieron iniciar las interfaces:',error.message);
 await stop(1);
}
