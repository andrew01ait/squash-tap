/** Minimal DOM for renderer wiring; viewport and native details behavior are tested in Chromium. */
export class InsightNode {
  constructor(tag){
    this.tag=tag;this.children=[];this.label='';this.listeners={};this.handlers=this.listeners;this.attributes={};this.dataset={};
    this.classList={add:(value)=>{this.className=[this.className,value].filter(Boolean).join(' ');}};
  }
  append(...children){for(const node of children)node.parent=this;this.children.push(...children);}
  prepend(...children){for(const node of children)node.parent=this;this.children.unshift(...children);}
  remove(){if(this.parent)this.parent.children=this.parent.children.filter(node=>node!==this);}
  replaceChildren(...children){this.children=[];this.append(...children);}
  set textContent(value){this.label=value;this.children=[];}
  get textContent(){return this.label+this.children.map(n=>n.textContent).join(' ');}
  setAttribute(name,value){this.attributes[name]=value;}
  addEventListener(name,fn){this.listeners[name]=fn;}
  all(){return [this,...this.children.flatMap(n=>n.all())];}
  querySelectorAll(selector){
    const matches=selector.match(/^([\w-]*)(?:\.([\w-]+))?(\[open\])?$/);
    if(!matches)throw Error('Unsupported test selector: '+selector);
    const [,tag,cls,opened]=matches;
    return this.all().slice(1).filter(node=>(!tag||node.tag===tag)&&(!cls||node.className?.split(' ').includes(cls))&&(!opened||node.open));
  }
  querySelector(selector){return this.querySelectorAll(selector)[0];}
}
